# Генерации прямо в приложении

Приложение рисует через посредника (relay) из репозитория бота `raccoonas-bot`,
ветка `claude/android-app-relay`, папка `apprelay/`: основной вариант — бесплатный
Cloudflare Worker (`worker.js`), запасной — компьютер студии (`server.mjs`).
Пошаговая настройка — в `apprelay/README.md` того репозитория.

Адрес ретранслятора приложение берёт из `app/api.json` на сайте:

```json
{"bot_api": "https://artraccoon-relay.<аккаунт>.workers.dev/"}
```

Пока поле пустое, приложение работает в запасном режиме — отправляет описание в бота в Telegram.
