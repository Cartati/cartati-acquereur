"""Vérifie le contrat public de A produit par le test Springdoc."""
from pathlib import Path
import json
import sys

root = Path(__file__).resolve().parents[1]

def canonical(path):
    doc = json.loads(path.read_text())
    return json.dumps(doc, sort_keys=True, ensure_ascii=False, indent=2) + "\n"

generated = canonical(root / "acquereur/target/acquereur.json")
reference = root / "contracts/acquereur.json"
if sys.argv[1:] == ["--write"]:
    reference.write_text(generated)
elif reference.read_text() != generated:
    sys.exit("Écart du contrat acquéreur. Examiner le diff et faire valider tout changement.")
