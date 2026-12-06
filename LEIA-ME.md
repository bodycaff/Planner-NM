# Planner NM — criar o APK

A app é a mesma do Claude. Aqui o login é feito com email e palavra-passe (Firebase), e cada conta só vê os seus dados.

## 1. Firebase (login + base de dados) — uma vez, grátis
1. Vai a https://console.firebase.google.com → **Adicionar projeto** (ex.: `planner-nm`).
2. **Authentication → Começar → Email/Palavra-passe → Ativar**.
3. **Firestore Database → Criar base de dados** (modo produção, região `europe-west2` Londres).
4. Em **Firestore → Regras**, cola o conteúdo de `firestore.rules` e publica.
5. **Definições do projeto → As tuas apps → Web (</>)** → regista a app → copia o objeto `firebaseConfig` para `www/config.js`.

## 2a. Criar o APK sem instalar nada (GitHub)
1. Cria um repositório privado no GitHub e envia esta pasta toda (incluindo `.github`).
2. Separador **Actions → Build APK → Run workflow**.
3. Após ~5 min, abre a execução e descarrega `planner-nm-apk` → `app-debug.apk`.
4. Passa o APK para o Xiaomi Pad / telemóvel e instala (permitir "instalar apps desconhecidas").

## 2b. Ou no teu PC (Android Studio)
```
npm install
npx cap add android
npx cap sync android
npx cap open android
```
No Android Studio: **Build → Build App Bundle(s)/APK(s) → Build APK(s)**.

## Atualizar a app
Altera os ficheiros em `www/`, volta a correr o workflow (ou `npx cap sync android`) e reinstala o APK.

## Notas
- Na primeira utilização precisa de internet (login e scripts do Firebase); depois guarda offline e sincroniza.
- O APK "debug" serve para uso pessoal. Para a Play Store é preciso um APK/AAB assinado.
- Cada documento do Firestore aguenta ~1 MB: uma página do caderno com muitíssima escrita à mão pode chegar ao limite.
- Os dados guardados no Claude não passam automaticamente para a app Android (são contas diferentes).
