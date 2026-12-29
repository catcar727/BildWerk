#!/usr/bin/env python3
"""Nachgebauter Liene Photo Printer (WLAN-Protokoll aus PrinterLink.java) für die Tests: nimmt Aufträge an und legt die Bilder in den Ordner druck/."""
import json, os, secrets, socket, struct, threading, time
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
P = 0xFFFFFFFFFFFFFFC5  # größte Primzahl unter 2^64
auftraege = []

def aes(key, d, enc):
    c = Cipher(algorithms.AES(key), modes.ECB()); x = c.encryptor() if enc else c.decryptor()
    return x.update(d + bytes(-len(d) % 16)) + x.finalize()

def rahmen(kanal, inter, body, enc=5, nr=[0]):
    nr[0] += 1
    f = bytes([0x7E, 100, 0, kanal, inter, 3]) + struct.pack('<IIHHH', 0, nr[0], 0, 0, enc << 10 | len(body)) + body
    return f + bytes([sum(f[1:]) & 255, 0x7E])

class Kunde:
    def __init__(s, c): s.c = c; s.key = None; s.datei = b''; s.job = {}; s.stand = 0
    def genau(s, n):
        d = b''
        while len(d) < n:
            x = s.c.recv(n - len(d))
            if not x: raise EOFError
            d += x
        return d
    def lies(s):
        k = s.genau(20); assert k[:3] == b'\x7e\x64\x00', k
        fl = struct.unpack('<H', k[18:20])[0]; b = s.genau((fl & 0x3FF) + 2); assert b[-1] == 0x7E and (sum(k[1:]) + sum(b[:-2])) & 255 == b[-2], 'Prüfsumme'
        return k[3], k[4], bool(fl & 0x2000), b[:-2]
    def antwort(s, o): s.c.sendall(rahmen(1, 6, aes(s.key, json.dumps(o).encode(), True)))
    def lauf(s):
        while True:
            kanal, inter, datei, b = s.lies()
            if inter == 16:
                a = secrets.randbelow(P - 4) + 2; p = b'%016X' % P
                s.c.sendall(rahmen(0xFF, 17, bytes(4) + p + b'%016X' % pow(2, a, P)))
            elif inter == 18:
                s.key = (b'%X' % pow(int(b[:16], 16), a, P)).ljust(16, b'\0')
                s.c.sendall(rahmen(0xFF, 19, b'ok' if aes(s.key, b[16:], False) == p else b'nein', 0))
            elif datei:
                s.datei += aes(s.key, b, False)[4:]
                if len(s.datei) >= s.job['file_size']:
                    os.makedirs('druck', exist_ok=True); n = f'druck/{len(auftraege) + 1}.jpg'
                    open(n, 'wb').write(s.datei[:s.job['file_size']]); auftraege.append(dict(s.job, datei=n)); print('  Drucker: Bild erhalten', n, flush=True)
            else:
                o = json.loads(aes(s.key, b, False).rstrip(b'\0')); m = o['method']; r = {}
                if m == 'get_prop': r = {'device_info': {'model': 'Testdrucker', 'fw_ver': '1.0', 'sn_all': 'TEST', 'media_size': 5012}}
                elif m == 'device_status': r = {'error': 0, 'category': 'idle', 'battery': 80}
                elif m == 'print_job': s.job = o['params']; s.datei = b''; s.stand = 0; r = {'job_id': 7}
                elif m == 'job_info': s.stand += 1; r = {'job_state': ['downloading', 'printing_Y', 'finished'][min(s.stand - 1, 2)], 'error': 0}
                s.antwort({'id': o['id'], 'result': r})

def bedienen(c):
    try: Kunde(c).lauf()
    except (EOFError, OSError): pass

def starten(port=5556):
    s = socket.socket(); s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1); s.bind(('0.0.0.0', port)); s.listen()
    def an():
        while True: threading.Thread(target=bedienen, args=(s.accept()[0],), daemon=True).start()
    threading.Thread(target=an, daemon=True).start()
