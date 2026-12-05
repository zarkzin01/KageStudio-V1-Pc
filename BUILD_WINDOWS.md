# KageStudio — build para Windows

O repositório contém o pacote-fonte `KageStudio-Windows-Enhanced.zip`. O workflow de Windows tenta identificar automaticamente um projeto Python (PyInstaller) ou Electron (npm run dist) dentro do ZIP e gerar o executável.

## Gerar o EXE

1. Abra a aba **Actions** deste repositório.
2. Selecione **Build KageStudio for Windows**.
3. Clique em **Run workflow** e confirme em **Run workflow**.
4. Aguarde o resultado. Se concluir, abra a execução e baixe o artefato **KageStudio-Windows-EXE**.

Se o build falhar, abra a execução e consulte o passo em vermelho. O erro mostrará qual arquivo de entrada ou configuração está faltando.

**Importante:** este workflow empacota o código que já está dentro do ZIP; ele não transforma um ZIP sem código-fonte em um editor completo. Recursos de edição avançada só estarão disponíveis se já estiverem implementados no projeto.
