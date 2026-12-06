"""Erzeugt rsrc_windows_amd64.syso mit dem Programm-Icon (RT_ICON + RT_GROUP_ICON) für den Go-Linker."""
import struct, sys
ico = open(sys.argv[1], 'rb').read()
_, typ, count = struct.unpack_from('<HHH', ico, 0)
imgs = []
for i in range(count):
    w, h, cc, res, planes, bits, size, off = struct.unpack_from('<BBBBHHII', ico, 6 + i * 16)
    imgs.append((w, h, cc, planes, bits, ico[off:off + size]))
group = struct.pack('<HHH', 0, 1, len(imgs)) + b''.join(
    struct.pack('<BBBBHHIH', w, h, cc, 0, planes or 1, bits or 32, len(d), i + 1) for i, (w, h, cc, planes, bits, d) in enumerate(imgs))

# Verzeichnisbaum: Typ -> ID -> Sprache -> Daten
types = [(3, [(i + 1, d[5]) for i, d in enumerate(imgs)]), (14, [(1, group)])]
LANG = 0x0407
dirs = bytearray()
def dirhdr(n): return struct.pack('<IIHHHH', 0, 0, 0, 0, 0, n)
# Größen vorab berechnen
root_size = 16 + 8 * len(types)
type_dir_sizes = [16 + 8 * len(items) for _, items in types]
lang_dir_count = sum(len(items) for _, items in types)
lang_dir_size = 16 + 8
off_type_dirs = root_size
off_lang_dirs = off_type_dirs + sum(type_dir_sizes)
off_data_entries = off_lang_dirs + lang_dir_count * lang_dir_size
off_data = off_data_entries + lang_dir_count * 16
off_data = (off_data + 7) & ~7

out = bytearray(dirhdr(len(types)))
pos = off_type_dirs
for (t, items), sz in zip(types, type_dir_sizes):
    out += struct.pack('<II', t, 0x80000000 | pos); pos += sz
lang_i = 0
for (t, items) in types:
    out += dirhdr(len(items))
    for (iid, _) in items:
        out += struct.pack('<II', iid, 0x80000000 | (off_lang_dirs + lang_i * lang_dir_size)); lang_i += 1
for k in range(lang_dir_count):
    out += dirhdr(1) + struct.pack('<II', LANG, off_data_entries + k * 16)
datas = [d for (_, items) in types for (_, d) in items]
reloc_offsets = []
dpos = off_data
data_blob = bytearray()
for d in datas:
    reloc_offsets.append(len(out))
    out += struct.pack('<IIII', dpos, len(d), 0, 0)
    data_blob += d
    pad = (-len(d)) & 7
    data_blob += b'\0' * pad
    dpos += len(d) + pad
out += b'\0' * (off_data - len(out))
out += data_blob

sec_off = 20 + 40
reloc_off = sec_off + len(out)
sym_off = reloc_off + 10 * len(reloc_offsets)
coff = struct.pack('<HHIIIHH', 0x8664, 1, 0, sym_off, 1, 0, 0)
sec = struct.pack('<8sIIIIIIHHI', b'.rsrc', 0, 0, len(out), sec_off, reloc_off, 0, len(reloc_offsets), 0, 0x40000040)
relocs = b''.join(struct.pack('<IIH', o, 0, 3) for o in reloc_offsets)  # IMAGE_REL_AMD64_ADDR32NB
sym = struct.pack('<8sIhHBB', b'.rsrc', 0, 1, 0, 3, 0) + struct.pack('<I', 4)
open(sys.argv[2], 'wb').write(coff + sec + bytes(out) + relocs + sym)
print('syso', len(imgs), 'Bilder,', len(coff + sec + out + relocs + sym), 'Bytes')
