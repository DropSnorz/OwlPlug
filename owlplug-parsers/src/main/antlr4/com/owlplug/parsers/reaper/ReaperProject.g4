grammar ReaperProject;

root: . name (SPACE value)* element* CLOSE_NODE BOL* EOF;
node: OPEN_NODE name (SPACE value)* element* (SPACE)* CLOSE_NODE;
element: node | leaf;
name: prop;
value: prop;
prop: STRING | ANY+;
leaf: RAW_STRING | (BOL (SPACE | ANY | STRING )*);
STRING: '"' ~'"'* '"';
RAW_STRING: BOL SPACE* '|' ~'\n'*;
OPEN_NODE: BOL SPACE* '<';
CLOSE_NODE: BOL SPACE* '>';
SPACE: ' ';
BOL: '\n' ;
WS: [\r\t]+ -> skip;
// Match whole runs of characters: plugin state chunks (base64) would otherwise create one token per character.
// '<' stays a single token as the root rule relies on it, \r and \t are left to WS.
ANY: '<' | ~[ \n\r\t<]+;
