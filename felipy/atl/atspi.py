"""Print the AT-SPI tree, which Linux screen readers read, once a label appears."""

from collections.abc import Iterator
from sys import stdout
from time import monotonic, sleep

import gi  # pyrefly: ignore[missing-import] only in the container

gi.require_version('Atspi', '2.0')
from gi.repository import Atspi  # noqa: E402  # pyrefly: ignore[missing-import]


def describe(node: Atspi.Accessible, depth: int = 0) -> Iterator[str]:
    """Yield one line per node: indented role, then text or name."""
    text = Atspi.Text.get_text(node, 0, -1) if node.get_text_iface() else ''
    yield f'{"  " * depth}{node.get_role_name()} {text or node.get_name() or ""}'.replace(
        '\n', r'\n'
    ).rstrip()
    for index in range(node.get_child_count()):
        yield from describe(node.get_child_at_index(index), depth + 1)


def read_screen(timeout: float = 30) -> list[str]:  # seconds
    """Poll the desktop until any app shows a label."""
    deadline = monotonic() + timeout
    while True:
        lines = list(describe(Atspi.get_desktop(0)))
        if monotonic() > deadline or any(line.lstrip().startswith('label ') for line in lines):
            return lines
        sleep(0.5)


stdout.write('\n'.join(read_screen()) + '\n')
