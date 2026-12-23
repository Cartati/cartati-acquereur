"""Démarrage éphémère local de la chaîne jusqu'au vrai Switch de l'équipe B."""
import base64
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request

REPO = Path(__file__).resolve().parents[1]
SOCLE = REPO.parent / "cartati-socle"
SWITCH = REPO.parent / "cartati-switch"
H2 = Path.home() / ".m2/repository/com/h2database/h2/2.2.224/h2-2.2.224.jar"


def openssl(*args, data=None):
    return subprocess.check_output(["openssl", *args], input=data, stderr=subprocess.DEVNULL)


def keypair():
    pem = openssl("genpkey", "-algorithm", "RSA", "-pkeyopt", "rsa_keygen_bits:2048")
    private = openssl("pkcs8", "-topk8", "-nocrypt", "-outform", "DER", data=pem)
    public = openssl("pkey", "-pubout", "-outform", "DER", data=pem)
    return base64.b64encode(private).decode(), base64.b64encode(public).decode()


class Platform:
    def __init__(self):
        self.processes = []
        self.sockets = [socket.socket() for _ in range(5)]
        for sock in self.sockets:
            sock.bind(("127.0.0.1", 0))
        self.ports = [s.getsockname()[1] for s in self.sockets]

    def start(self, folder, name, **properties):
        index = len(self.processes)
        jar, = (folder / "target").glob("*.jar")
        self.sockets[index].close()
        eureka = f"http://127.0.0.1:{self.ports[0]}/eureka/"
        env = dict(PATH=os.environ["PATH"], HOME=os.environ["HOME"], LANG="C.UTF-8",
                   SERVER_ADDRESS="127.0.0.1", SERVER_PORT=str(self.ports[index]),
                   SPRING_APPLICATION_NAME=name, EUREKA_URL=eureka,
                   EUREKA_INSTANCE_HOSTNAME="127.0.0.1", EUREKA_INSTANCE_PREFERIPADDRESS="false",
                   EUREKA_INSTANCE_LEASERENEWALINTERVALINSECONDS="3",
                   EUREKA_CLIENT_REGISTRYFETCHINTERVALSECONDS="3",
                   SPRING_DATASOURCE_URL="jdbc:h2:mem:local;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                   SPRING_DATASOURCE_USERNAME="sa", SPRING_DATASOURCE_PASSWORD=secrets.token_hex(12),
                   EUREKA_SERVER_RESPONSE_CACHE_UPDATE_INTERVAL_MS="1500",
                   SPRING_CLOUD_LOADBALANCER_CACHE_ENABLED="false", **properties)
        process = subprocess.Popen([
            "java", "-Xmx128m", "-Xss512k", "-XX:ActiveProcessorCount=2", "-XX:+UseSerialGC",
            f"-Dloader.path={H2}", "-cp", str(jar), "org.springframework.boot.loader.launch.PropertiesLauncher",
            f"--eureka.client.service-url.defaultZone={eureka}"
        ], env=env, cwd=folder, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        self.processes.append(process)
        for _ in range(120):
            if process.poll() is not None:
                raise RuntimeError("Arrêt inattendu de " + name)
            try:
                with socket.create_connection(("127.0.0.1", self.ports[index]), 0.3):
                    print(name, "prêt", flush=True)
                    return
            except OSError:
                time.sleep(1)
        raise TimeoutError(name)

    def close(self):
        for process in reversed(self.processes):
            process.terminate()
            try:
                process.wait(timeout=12)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
        for sock in self.sockets:
            sock.close()

    def call(self, path, body=None, token=None, expected=200):
        headers = {"Content-Type": "application/json", "X-User-Id": "00000000-0000-0000-0000-000000000001"}
        if token:
            headers["Authorization"] = "Bearer " + token
        request = urllib.request.Request(f"http://127.0.0.1:{self.ports[4]}/api/{path}",
                                         data=None if body is None else json.dumps(body).encode(),
                                         headers=headers)
        for _ in range(35):
            try:
                with urllib.request.urlopen(request, timeout=18) as response:
                    status = response.status
                    data = json.loads(response.read() or b"{}")
            except urllib.error.HTTPError as err:
                status, data = err.code, {}
            if status == expected:
                return data
            if status != 503 or path.endswith("/paiement"):
                raise RuntimeError(f"HTTP {status} au lieu de {expected} pour {path}")
            time.sleep(2)
        raise TimeoutError(path)

    def scenario(self, switch):
        private, public = keypair()
        phone = "0600000000"
        password, new = ("Aa1" + secrets.token_hex(12) for _ in range(2))
        self.start(SOCLE / "discovery-service", "discovery-service")
        self.start(SOCLE / "user-service", "user-service", JWT_PRIVATE_KEY=private, JWT_PUBLIC_KEY=public,
                   ADMIN_PHONE=phone, ADMIN_PASSWORD=password)
        self.start(switch, "switch-service", SPRING_JPA_HIBERNATE_DDL_AUTO="create-drop",
                   CARTATI_SECURITE_CLEEMPREINTE=secrets.token_hex(24))
        self.start(REPO / "acquereur", "acquereur-service", JWT_PUBLIC_KEY=public,
                   PAYMENT_FINGERPRINT_KEY=secrets.token_hex(24))
        self.start(SOCLE / "gateway-service", "gateway-service", JWT_PUBLIC_KEY=public)
        self.call("users/me", expected=401)
        temp = self.call("auth/login", dict(phoneNumber=phone, password=password))["token"]
        self.call("users/me", token=temp, expected=403)
        self.call("auth/change-password", dict(currentPassword=password, newPassword=new), temp, 204)
        token = self.call("auth/login", dict(phoneNumber=phone, password=new))["token"]
        base = "acquereur/v1/"
        self.call(base + "produits", token=token)
        time.sleep(9)
        # Numéros fictifs de test. Aucun contenu de requête ni de réponse dans les rapports.
        for pan, state in [("4000000000000002", "AUTORISEE"), ("4111111111111111", "REFUSEE")]:
            order = self.call(base + "commandes", dict(produit="ATLAS_PRO"), token)
            path = base + "commandes/" + order["commandeId"] + "/paiement"
            body = dict(montant=order["montant"], carte=dict(numero=pan, expiration="12/45", cvv="000"))
            result = self.call(path, body, token)
            if result["statut"] != state or self.call(path, body, token)["transactionId"] != result["transactionId"]:
                raise RuntimeError("Décision ou idempotence inattendue")
            if state == "AUTORISEE":
                time.sleep(11)
                status = self.call(base + "transactions/" + result["transactionId"], token=token)
                if status["statut"] != state:
                    raise RuntimeError("Consultation incohérente")
            print(state, "et rejeu vérifiés, banque simulée chez B", flush=True)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(prefix="cartati-b-") as tmp:
        archive = subprocess.check_output(["git", "-C", str(SWITCH), "archive", "HEAD", "switch-service"])
        subprocess.run(["tar", "-xC", tmp], input=archive, check=True)
        folder = Path(tmp) / "switch-service"
        subprocess.run(["./mvnw", "-q", "-DskipTests", "package"], cwd=folder, check=True)
        platform = Platform()
        try:
            platform.scenario(folder)
        finally:
            platform.close()
