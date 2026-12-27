# 📦 Mini-WMS • Sistema de Conferência Cega (Mobile + Web + API)

Sistema completo de gerenciamento de recebimento logístico (**WMS**) desenvolvido de ponta a ponta para substituir conferências manuais em papel por leitura de código de barras via smartphone, com tolerância a falhas de internet (**offline-first**) e monitoramento em tempo real.

---

## 🌐 Links do Projeto em Produção

* **🖥️ Torre de Controle (Painel Web):** [Acessar no Streamlit](https://mini-wms-painel-qboquqid8szxuphzfxkkib.streamlit.app/)
* **⚡ API REST (Swagger Docs):** [Acessar no Render](https://mini-wms-api.onrender.com/docs)
* **📱 Download do App Android (.apk):** [Baixar na aba Releases](https://github.com/FernandoLouzada17/mini-wms-android/releases)

---

## 🏗️ Arquitetura e Tecnologias

| Camada | Tecnologias | Hospedagem |
| :--- | :--- | :--- |
| **App Coletor (Mobile)** | Kotlin, Jetpack Compose (Material 3), CameraX, ML Kit, Retrofit | APK Android |
| **Painel Web (Torre)** | Python, Streamlit, Pandas, Requests | Streamlit Cloud |
| **Backend (API)** | Python, FastAPI, Uvicorn | Render |
| **Banco de Dados** | PostgreSQL | Supabase |

---

## ✨ Principais Funcionalidades

* **Conferência Cega:** O operador bipa os produtos sem visualizar a quantidade esperada na nota, eliminando vícios de contagem e aumentando a acuracidade do estoque.
* **Leitor de Código de Barras Nativo:** Leitura rápida de códigos **EAN-13** via câmera do celular (CameraX + Google ML Kit) com feedback sonoro (bipe de coletor) e vibração.
* **Modo Offline-First:** Bipagens ficam salvas localmente na fila do dispositivo e são sincronizadas com a nuvem assim que houver conexão (Wi-Fi ou 4G), com tratamento contra duplicidade.
* **Importação de XML e Etiquetas:** Upload de arquivos XML de NF-e real, gerador de NF-e de teste em 1 clique e geração automática de etiquetas EAN-13 na tela para testes.
* **Apuração Automática de Divergências:** Ao finalizar a nota, o sistema calcula automaticamente se houve **Acuracidade 100%** ou lista faltas, sobras e itens fora da nota.

---

## 🧪 Como Testar Agora

1. Baixe e instale o **Mini-WMS.apk** na aba de Releases deste repositório.
2. Abra a [Torre de Controle Web](https://mini-wms-painel-qboquqid8szxuphzfxkkib.streamlit.app/), acesse a aba **Importar NF-e (XML)** e clique em **Gerar e Importar NF-e de Teste**.
3. Acesse a aba **Etiquetas EAN-13 (Teste)** para exibir os códigos de barras na tela do computador.
4. Abra o app **Mini-WMS** no celular, toque em **Atualizar**, selecione a nota, aponte a câmera para os códigos, sincronize e finalize a conferência.
