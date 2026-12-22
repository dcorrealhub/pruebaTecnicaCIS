"""Pruebas del bloqueo de secretos. Ejecutar: python3 .claude/hooks/test_bloquear_secretos.py

Los secretos falsos se arman por partes para que este archivo no active el propio hook ni gitleaks.
"""
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from exportar_transcripcion import censurar
from patrones_secretos import buscar

HOOK = Path(__file__).with_name("bloquear_secretos.py")
TOKEN = "gh" + "p_" + "a1B2" * 9
CLAVE = "pass" + "word"


class BloqueoDeSecretos(unittest.TestCase):
    def setUp(self):
        temporal = tempfile.TemporaryDirectory()
        self.addCleanup(temporal.cleanup)
        self.repo = Path(temporal.name)
        self.git("init", "-q")

    def git(self, *args):
        subprocess.run(["git", *args], cwd=self.repo, check=True, capture_output=True)

    def escribir(self, nombre, texto, agregar=False):
        ruta = self.repo / nombre
        ruta.parent.mkdir(parents=True, exist_ok=True)
        ruta.write_text(texto, encoding="utf-8")
        if agregar:
            self.git("add", "-f", nombre)

    def claude(self, comando="git commit -m x", entrada=None):
        entrada = entrada or json.dumps({"tool_input": {"command": comando}})
        entorno = {**os.environ, "CLAUDE_PROJECT_DIR": str(self.repo)}
        return subprocess.run([sys.executable, HOOK], input=entrada, text=True, capture_output=True, env=entorno)

    def staged(self):
        return subprocess.run([sys.executable, HOOK, "--staged"], cwd=self.repo, text=True, capture_output=True)

    def test_bloquea_token_en_stage_sin_mostrarlo(self):
        self.escribir("notas.md", f"linea\n{TOKEN}\n", agregar=True)
        for resultado in (self.claude(), self.staged()):
            self.assertEqual(resultado.returncode, 2)
            self.assertIn("notas.md:2", resultado.stderr)
            self.assertNotIn(TOKEN, resultado.stderr)

    def test_bloquea_add_y_commit_encadenados(self):
        self.escribir("nuevo.txt", TOKEN)
        self.assertEqual(self.claude("git add . && git commit -m x").returncode, 2)

    def test_bloquea_commit_con_opciones_de_git(self):
        self.escribir("nuevo.txt", TOKEN)
        self.assertEqual(self.claude("git -C . -c a.b=c commit -am x").returncode, 2)

    def test_bloquea_credenciales_literales(self):
        casos = {
            "application.yml": f"  {CLAVE}: Sup3rClave",
            "app.properties": f"spring.datasource.{CLAVE}=Sup3rClave",
            "Config.java": f'String {CLAVE} = "Sup3rClave";',
            "url.md": "postgres://usuario:" + "Sup3rClave@localhost/db",
        }
        for nombre, texto in casos.items():
            with self.subTest(nombre):
                self.escribir(nombre, texto, agregar=True)
                self.assertIn(nombre, self.staged().stderr)

    def test_bloquea_archivos_de_credenciales(self):
        for nombre in (".env", "service/.env.local", "llave.pem"):
            with self.subTest(nombre):
                self.escribir(nombre, "x", agregar=True)
                self.assertIn(nombre, self.staged().stderr)

    def test_permite_variables_marcadores_y_expresiones(self):
        self.escribir("application.yml", f"{CLAVE}: ${{DB_PASSWORD}}\n", agregar=True)
        self.escribir("application-test.yml", f'{CLAVE}: ""\n', agregar=True)
        self.escribir(".env.example", "DB_PASSWORD=cambia-esto-localmente\n", agregar=True)
        self.escribir("Lector.java", "var token = leerToken();\n", agregar=True)
        self.assertEqual(self.staged().returncode, 0, self.staged().stderr)
        self.assertEqual(self.claude().returncode, 0)

    def test_distingue_comilla_de_cierre_de_un_valor(self):
        self.escribir("buscar.py", f"linea.startswith('{CLAVE}=')][0].split('=')\n", agregar=True)
        self.assertEqual(self.staged().returncode, 0, self.staged().stderr)
        self.escribir("datos.py", f"{{'{CLAVE}': 'Sup3rClave'}}\n", agregar=True)
        self.assertIn("datos.py", self.staged().stderr)

    def test_la_sesion_exportada_no_activa_el_bloqueo(self):
        texto = f"{CLAVE}: 'Sup3rClave'\nx = '{CLAVE}=\" otro: texto\"' {TOKEN}\nnormal"
        self.assertTrue(buscar(texto, "sesion.md"))
        censurado = censurar(texto)
        self.assertEqual([buscar(linea, "sesion.md") for linea in censurado.split("\n")], [[], [], []])
        self.assertNotIn("Sup3rClave", censurado)
        self.assertIn("normal", censurado)

    def test_permite_eliminar_un_secreto(self):
        self.escribir("notas.md", TOKEN, agregar=True)
        self.git("-c", "user.name=t", "-c", "user.email=t@t", "commit", "-qm", "x")
        self.escribir("notas.md", "limpio\n", agregar=True)
        self.assertEqual(self.staged().returncode, 0)

    def test_ignora_comandos_que_no_son_commit(self):
        self.escribir("nuevo.txt", TOKEN)
        self.assertEqual(self.claude("git status; ls").returncode, 0)

    def test_falla_cerrado(self):
        self.assertEqual(self.claude(entrada="no es json").returncode, 2)


if __name__ == "__main__":
    unittest.main()
