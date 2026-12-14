/* OwlPlug
 * Copyright (C) 2021 Arthur <dropsnorz@gmail.com>
 *
 * This file is part of OwlPlug.
 *
 * OwlPlug is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3
 * as published by the Free Software Foundation.
 *
 * OwlPlug is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with OwlPlug.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.owlplug.core.ui;

import com.owlplug.core.model.IDirectory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Builds directory tree items from a set of items identified by a "/" separated path.
 * Directories containing only one subdirectory and nothing else are merged together in one node.
 *
 * @param <T> type of the tree leaves
 */
public class PathTreeBuilder<T> {

  /**
   * Creates the directory node for a path segment.
   */
  @FunctionalInterface
  public interface DirectoryFactory<T> {

    /**
     * Creates a directory node.
     *
     * @param name  directory name (last path segment)
     * @param path  directory path, with a trailing slash
     * @param items mutable list filled by the builder with every item located under this directory
     * @return the directory node value
     */
    IDirectory create(String name, String path, List<T> items);
  }

  private final Function<T, String> pathExtractor;
  private final DirectoryFactory<T> directoryFactory;
  private BiConsumer<T, FilterableTreeItem<Object>> leafDecorator = (item, node) -> { };
  private Predicate<IDirectory> mergeable = dir -> true;
  private Predicate<IDirectory> rootFilter = dir -> true;
  private Consumer<IDirectory> rootInitializer = dir -> { };

  public PathTreeBuilder(Function<T, String> pathExtractor, DirectoryFactory<T> directoryFactory) {
    this.pathExtractor = pathExtractor;
    this.directoryFactory = directoryFactory;
  }

  /**
   * Hook called on each leaf tree item, for example to add child nodes.
   */
  public PathTreeBuilder<T> leafDecorator(BiConsumer<T, FilterableTreeItem<Object>> leafDecorator) {
    this.leafDecorator = leafDecorator;
    return this;
  }

  /**
   * Directories rejected by this predicate are never merged with a parent or a child directory.
   */
  public PathTreeBuilder<T> mergeable(Predicate<IDirectory> mergeable) {
    this.mergeable = mergeable;
    return this;
  }

  /**
   * Root directories rejected by this predicate are not displayed.
   */
  public PathTreeBuilder<T> rootFilter(Predicate<IDirectory> rootFilter) {
    this.rootFilter = rootFilter;
    return this;
  }

  /**
   * Hook called on each displayed root directory.
   */
  public PathTreeBuilder<T> rootInitializer(Consumer<IDirectory> rootInitializer) {
    this.rootInitializer = rootInitializer;
    return this;
  }

  /**
   * Builds one tree item per root directory. Root directories without any item are skipped.
   *
   * @param items          tree leaves
   * @param rootDirectories root directory paths
   * @return root tree items, in root directory iteration order
   */
  public List<FilterableTreeItem<Object>> build(Iterable<T> items, Collection<String> rootDirectories) {
    List<FilterableTreeItem<Object>> roots = new ArrayList<>();
    for (String directoryPath : rootDirectories) {
      String[] segments = directoryPath.split("/");
      // "/".split("/") is empty, which would leave head on the synthetic tree root.
      // The filesystem root is stored under the empty segment produced by absolute item paths.
      boolean isFilesystemRoot = segments.length == 0;
      if (isFilesystemRoot) {
        segments = new String[] {""};
      }
      // Each root gets its own file tree, and therefore its own directory values: nested roots
      // would otherwise share directories, and the display name and root flag set while building
      // one root would overwrite those of the other.
      String rootPrefix = String.join("/", segments) + "/";
      List<T> rootItems = new ArrayList<>();
      for (T item : items) {
        if (pathExtractor.apply(item).startsWith(rootPrefix)) {
          rootItems.add(item);
        }
      }
      Node head = generateFileTree(rootItems);
      for (String segment : segments) {
        head = head != null ? head.children.get(segment) : null;
      }
      if (head != null && head.value instanceof IDirectory directory && rootFilter.test(directory)) {
        if (isFilesystemRoot) {
          // The filesystem root directory name is empty
          directory.setDisplayName("/");
        }
        rootInitializer.accept(directory);
        FilterableTreeItem<Object> rootItem = new FilterableTreeItem<>(directory);
        rootItem.setExpanded(true);
        buildDirectoryTree(head, rootItem, "");
        roots.add(rootItem);
      }
    }
    return roots;
  }

  /**
   * Generates a file tree representation.
   * <pre>
   * [rootDir ->
   *   [ subDir1 -> [ item1 -> [] ],
   *     subDir2 -> [ item2 -> [] , item3 -> [] ]
   *   ]
   * ]
   * </pre>
   */
  private Node generateFileTree(Iterable<T> items) {
    Node root = new Node();

    for (T item : items) {
      Node node = root;
      String[] segments = pathExtractor.apply(item).split("/");
      StringBuilder currentPath = new StringBuilder();
      for (int i = 0; i < segments.length; i++) {
        String segment = segments[i];
        currentPath.append(segment).append("/");
        boolean isLeaf = i == segments.length - 1;

        Node child = node.children.get(segment);
        if (child == null) {
          child = new Node();
          if (isLeaf) {
            child.value = item;
          } else {
            child.items = new ArrayList<>();
            child.value = directoryFactory.create(segment, currentPath.toString(), child.items);
          }
          node.children.put(segment, child);
        }
        // Each directory holds every item located under it
        if (!isLeaf && child.items != null) {
          child.items.add(item);
        }
        node = child;
      }
    }
    return root;
  }

  /**
   * Builds the tree items from the file tree representation, merging directories
   * that contain only one subdirectory and nothing else.
   *
   * @param fileTree     file tree representation
   * @param node         parent tree item
   * @param mergedParent display name prefix of merged parent directories
   */
  @SuppressWarnings("unchecked")
  private void buildDirectoryTree(Node fileTree, FilterableTreeItem<Object> node, String mergedParent) {
    String mergedParentName = mergedParent == null ? "" : mergedParent;
    node.setExpanded(true);

    for (Node child : fileTree.children.values()) {
      if (!(child.value instanceof IDirectory directory)) {
        // Leaf reached, can't go deeper
        T leaf = (T) child.value;
        FilterableTreeItem<Object> leafItem = new FilterableTreeItem<>(leaf);
        node.getInternalChildren().add(leafItem);
        leafDecorator.accept(leaf, leafItem);

      } else if (canMergeWithChild(node, directory, child)) {
        mergedParentName = mergedParentName + directory.getName() + "/";
        buildDirectoryTree(child, node, mergedParentName);
        // Next directories of the current iteration must not be merged
        mergedParentName = "";

      } else {
        directory.setDisplayName(mergedParentName + directory.getName());
        // Next directories of the current iteration must not be merged
        mergedParentName = "";
        FilterableTreeItem<Object> item = new FilterableTreeItem<>(directory);
        node.getInternalChildren().add(item);
        buildDirectoryTree(child, item, mergedParentName);
      }
    }
  }

  private boolean canMergeWithChild(FilterableTreeItem<Object> parent, IDirectory directory, Node directoryNode) {
    if (directoryNode.children.size() != 1) {
      return false;
    }
    Object onlyChild = directoryNode.children.values().iterator().next().value;
    return onlyChild instanceof IDirectory childDirectory
        && mergeable.test(childDirectory)
        && mergeable.test(directory)
        && !(parent.getValue() instanceof IDirectory parentDirectory && !mergeable.test(parentDirectory));
  }

  private class Node {
    private final Map<String, Node> children = new HashMap<>();
    // Leaf item (T) or directory (IDirectory)
    private Object value;
    // Items located under a directory node, null for leaves
    private List<T> items;
  }

}
