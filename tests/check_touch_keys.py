#!/usr/bin/env python3
"""Compile the actual touch-key table and check key picker invariants."""
import pathlib
import subprocess
import tempfile

source = pathlib.Path('src/graphics/touch_overlay.cpp').read_text()
table = source[source.index('struct TouchKeyInfo {'):source.index('enum EditorAction')]
test = r'''
#include <cstdint>
#include <iterator>
using u8 = std::uint8_t;
''' + table + r'''
#include <cassert>
#include <set>
#include <string>
int main() {
    std::set<int> codes;
    std::set<std::string> names;
    int counts[5] = {};
    for (const auto& key : kTouchKeys) {
        assert(key.vk != 0 && key.tab < std::size(kTabNames));
        assert(codes.insert(key.vk).second);
        assert(names.insert(key.config_name).second);
        ++counts[key.tab];
    }
    for (int count : counts) assert(count > 0 && count <= 28);
    for (int key = 'A'; key <= 'Z'; ++key) assert(codes.count(key));
    for (int key = '0'; key <= '9'; ++key) assert(codes.count(key));
    for (int key = 112; key <= 135; ++key) assert(codes.count(key));
    for (int key = 96; key <= 111; ++key) if (key != 108) assert(codes.count(key));
    assert(codes.count(144) && codes.count(145));
}
'''
with tempfile.TemporaryDirectory() as tmp:
    path = pathlib.Path(tmp)
    (path / 'test.cpp').write_text(test)
    subprocess.run(['g++', '-std=c++20', '-Wall', '-Wextra', '-Werror', str(path / 'test.cpp'), '-o', str(path / 'test')], check=True)
    subprocess.run([str(path / 'test')], check=True)
print('Touch key table: OK')
