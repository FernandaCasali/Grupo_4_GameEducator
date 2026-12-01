import os
import tempfile
from pathlib import Path

# Modelo dos testes vai para uma pasta temporaria (nao suja ia-service/modelos).
# Precisa ser definido ANTES de importar app.main.
os.environ.setdefault("MODEL_PATH", str(Path(tempfile.mkdtemp()) / "classificador.joblib"))
