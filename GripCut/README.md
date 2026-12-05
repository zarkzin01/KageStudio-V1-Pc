# GripCut for Windows

Versão desktop independente inspirada nas funções identificadas no APK GripCut v3.9: importar vídeo, definir início/fim, aplicar corte central ou proporção de recorte e exportar MP4.

> Esta é uma implementação Windows nova. O APK Android não contém o projeto-fonte original; portanto, não é uma conversão binária nem uma reprodução garantida de todas as telas e funções do aplicativo Android.

## Executar
- Baixe o artefato **GripCut-Windows** na aba Actions do GitHub após a compilação terminar.
- Extraia o ZIP e execute `GripCut.exe`.
- Windows 10/11, 64 bits.

## Recursos desta primeira versão
- Abrir vídeo MP4/MOV/MKV (conforme codecs do FFmpeg).
- Consultar duração e resolução.
- Definir tempo inicial e final.
- Recorte central opcional em 16:9, 9:16, 1:1 ou 4:5.
- Exportar MP4 H.264/AAC.
- Barra de progresso e mensagens de erro.

## Limitações
É uma primeira versão funcional de corte e recorte, não um editor multipista completo. A pré-visualização usa o reprodutor padrão do Windows. Recursos do APK que não puderam ser confirmados/recuperados do código compilado não são presumidos como implementados.

## Build local
Python 3.11+ e FFmpeg no PATH:
```powershell
pip install -r requirements.txt
python app.py
```

## Build automático
O workflow `.github/workflows/build-windows.yml` compila o executável em um runner Windows e publica o ZIP como artefato do GitHub Actions.
