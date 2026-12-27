from __future__ import annotations

from html.parser import HTMLParser


class _TableCollector(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.tables: list[list[list[str]]] = []
        self._table_stack: list[list[list[str]]] = []
        self._row: list[str] | None = None
        self._cell_parts: list[str] | None = None

    def handle_starttag(self, tag: str, attrs) -> None:
        name = tag.lower()
        if name == "table":
            self._table_stack.append([])
        elif name == "tr" and self._table_stack:
            self._row = []
        elif name in ("td", "th") and self._row is not None:
            self._cell_parts = []
        elif name == "br" and self._cell_parts is not None:
            self._cell_parts.append(" ")

    def handle_endtag(self, tag: str) -> None:
        name = tag.lower()
        if name in ("td", "th") and self._cell_parts is not None and self._row is not None:
            text = "".join(self._cell_parts)
            self._row.append(" ".join(text.split()))
            self._cell_parts = None
        elif name == "tr" and self._row is not None and self._table_stack:
            if self._row:
                self._table_stack[-1].append(self._row)
            self._row = None
        elif name == "table" and self._table_stack:
            self.tables.append(self._table_stack.pop())

    def handle_data(self, data: str) -> None:
        if self._cell_parts is not None:
            self._cell_parts.append(data)


def parse_tables(html: str) -> list[list[list[str]]]:
    parser = _TableCollector()
    parser.feed(html or "")
    parser.close()
    return parser.tables
