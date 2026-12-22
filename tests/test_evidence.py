"""Offline checks. Never invoke ADB or access a live radio."""
import json
from pathlib import Path
import re
import sys
import unittest

ROOT = Path(__file__).resolve().parents[1]
RESEARCH = ROOT / 'research'
sys.path.insert(0, str(RESEARCH))
from conferir_firmware import cabecalho, termos
from verificar_controlador import comandos_ativos
from verificar_qualcomm import variante


class EvidenceTests(unittest.TestCase):
    def test_rate_sweep(self):
        record = json.loads((ROOT / 'results.json').read_text(encoding='utf8'))
        a = record['audio']
        self.assertEqual([r['hz'] for r in a['rate_sweep']], [16000, 24000, 48000])
        for row in a['rate_sweep']:
            self.assertEqual(row['bytes_accepted'], row['hz'] * a['channels']
                             * (a['bits_per_sample'] // 8) * a['seconds_per_buffer'])
            self.assertEqual(row['individual_bluetooth_media_outputs'], 0)
            self.assertFalse(row['play_started'])
        self.assertEqual(a['route_test_exit'], 3)
        self.assertFalse(a['media_transmission_confirmed'])
        for file in record['reports']:
            self.assertTrue((ROOT / file).is_file(), file)

    def test_local_links(self):
        for doc in ROOT.rglob('*.md'):
            text = doc.read_text(encoding='utf8')
            for link in re.findall(r'\]\(([^)]+)\)|(?:src|srcset|href)="([^"]+)"', text):
                target = (link[0] or link[1]).strip('<>').split('#')[0]
                if target and not target.startswith(('https://', 'http://')):
                    self.assertTrue((doc.parent / target).is_file(), (doc, target))

    def test_synthetic_tlv(self):
        data = bytes.fromhex('01180000') + bytes(12) + bytes.fromhex('1e0000029a91') + bytes(6)
        self.assertEqual(cabecalho(data), (30, 0x0200, 0x919A))
        for bad in (b'', data[:-1], b'\x02' + data[1:]):
            with self.assertRaises(ValueError):
                cabecalho(bad)

    def test_substrings_are_not_protocol_evidence(self):
        self.assertNotIn('LEAS', termos(b'RELEASE'))
        self.assertIn('LEAP', termos(b'LEAP_version'))

    def test_command_map(self):
        data = bytearray(64)
        self.assertEqual(comandos_ativos(data), [])
        data[41] = 0x80
        self.assertEqual(comandos_ativos(data), ['LE Set CIG Parameters'])
        with self.assertRaises(ValueError):
            comandos_ativos(data[:-1])

    def test_silent_variant(self):
        source = variante(RESEARCH)
        self.assertIn('new short[4*hz]', source)
        self.assertIn('16000,24000,48000', source)
        self.assertIn('track.setVolume(0f)', source)
        self.assertNotIn('return testarSaida(ctx,alvos,musica());', source)
