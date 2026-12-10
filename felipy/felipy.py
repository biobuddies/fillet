"""Greet from CPython embedded in an Android app."""

import sys


def greet() -> str:
    return f'Hello, world!\n\nPython {sys.version} on {sys.platform}'
