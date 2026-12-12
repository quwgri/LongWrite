#!/usr/bin/env python3
"""Дописывает безвредный комментарий к записи classes.dex в центральном каталоге ZIP.
Использование: pad_apk.py вход.apk выход.apk число_байт
Сам комментарий ничего не делает: Android и ZIP его игнорируют. Нужен только затем,
чтобы подогнать итоговый размер APK (см. build.sh, переменная TARGET_SIZE)."""
import struct, sys

src, dst, x = sys.argv[1], sys.argv[2], int(sys.argv[3])
d = bytearray(open(src, 'rb').read())
e = d.rfind(b'PK\x05\x06')
assert e >= 0, "нет конца центрального каталога"
total, cd_size, cd_off = struct.unpack('<HII', d[e + 10:e + 20])
pos = cd_off
for _ in range(total):
    assert d[pos:pos + 4] == b'PK\x01\x02'
    nlen, elen, clen = struct.unpack('<HHH', d[pos + 28:pos + 34])
    name = bytes(d[pos + 46:pos + 46 + nlen])
    end = pos + 46 + nlen + elen + clen
    if name == b'classes.dex':
        text = (b'LongWrite padding ' * (x // 18 + 1))[:x]
        d[pos + 32:pos + 34] = struct.pack('<H', clen + x)
        d[end:end] = text
        e += x
        d[e + 12:e + 16] = struct.pack('<I', cd_size + x)
        break
    pos = end
else:
    raise SystemExit("в APK нет classes.dex")
open(dst, 'wb').write(d)
