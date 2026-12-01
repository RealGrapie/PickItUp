<p align="right"><a href="README.md">English</a> | <b>Русский</b></p>

<p align="center">
  <img src="docs/logo.svg" width="128" height="128" alt="Логотип PickItUp!">
</p>

<h1 align="center">PickItUp!</h1>

<p align="center">
  Коды для получения заказов Ozon и Wildberries на часах Pebble: в пункте выдачи достаточно
  показать часы, телефон доставать не нужно.
</p>

<p align="center">
  <img src="docs/screenshots/watch.png" alt="Watchapp на Pebble 2 Duo, Pebble Time (QR Wildberries), Time Round, Time 2, Round 2 (Wildberries) и первом Pebble (список аккаунтов)">
</p>

<p align="center">
  <img src="docs/screenshots/phone-main-ru.png" width="280" alt="Приложение: главный экран">
  &nbsp;&nbsp;
  <img src="docs/screenshots/phone-settings-ru.png" width="280" alt="Приложение: настройки">
</p>

> [!NOTE]
> **Статус проекта:** PickItUp! поддерживается с помощью ИИ (код написан в основном Claude Code) и
> находится на ранней стадии: он начинался как личный проект. Возможны активные изменения и
> ошибки. Подробнее — в разделе [Участие в разработке](#участие-в-разработке).

## Как это работает

- **Приложение для Android** — вы один раз входите в Ozon или Wildberries прямо в приложении, а оно
  получает ваш код и отправляет его на часы. На одном телефоне может быть несколько аккаунтов
  (например, всей семьи или Ozon и Wildberries вместе): коды листаются свайпом. Приложение
  запускается само, когда часы запрашивают код, и может обновлять его в фоне (раз в N часов или
  каждый день в заданное время). Работают и аккаунты Ozon, которые сайт перевёл на другую страну
  (ozon.by, ozon.kz...).
- **Watchapp** — сам рисует код (Ozon — штрихкод Code 128, Wildberries — QR-код) и хранит его на
  часах, поэтому показывает код и без связи с телефоном; Wildberries выдаёт коды на неделю вперёд,
  и в полночь часы сами переходят на новый. Одна сборка для всех Pebble: Pebble, Pebble Steel, Pebble Time,
  Time Steel, Time Round, Pebble 2, Pebble 2 Duo, Pebble Time 2, Pebble Round 2.

Кнопки часов: SELECT — штрихкод / QR, долгое нажатие SELECT — ссылка на
приложение для телефона (закрывается кнопкой BACK), UP / DOWN — предыдущий / следующий аккаунт
(если их несколько, watchapp открывается со списком аккаунтов). Внизу экрана видно, когда код
обновлялся ("upd today 14:05" или "outdated").

Приложение для телефона сделано в стиле Material 3: светлая и тёмная тема, цвета Material You,
русский и английский язык. Оно показывает тот же код на телефоне, какие часы подключены и
получили ли они каждый код, а для скриншотов есть демо-режим. Новые версии приложение само ищет в GitHub
Releases и ставит обновление в два нажатия (Android один раз попросит разрешить установку
из PickItUp!).

## Установка

Нужны Android 12+ и приложение Pebble (Core Devices).

1. Скачайте `pickitup.apk` (кнопка GitHub ниже или [Releases](https://github.com/RealGrapie/PickItUp/releases/latest)),
   установите и войдите в Ozon или Wildberries.
2. Установите watchapp из Pebble App Store или Rebble либо поставьте `pickitup.pbw` из того же
   релиза через приложение Pebble.

<p align="center">
  <a href="https://github.com/RealGrapie/PickItUp/releases/latest/download/pickitup.apk"><img src="docs/badges/github-ru.svg" height="48" alt="Доступно на GitHub"></a>
  &nbsp;
  <a href="https://apps.repebble.com/a085bb50ce2e4a239f1a1870"><img src="docs/badges/pebble-appstore-ru.svg" height="48" alt="Доступно в Pebble App Store"></a>
  &nbsp;
  <a href="https://apps.rebble.io/en_US/application/6adfa2c6d0da320009a522f3"><img src="docs/badges/rebble-ru.svg" height="48" alt="Доступно в Rebble App Store"></a>
</p>

## Сборка

- Часы: Pebble SDK 4.44 — `cd watch && pebble build` → `build/watch.pbw`
- Android: `cd android && ./gradlew assembleRelease` (JDK 17+, Android SDK 37) →
  `app/build/outputs/apk/release/app-release.apk`. Юнит-тесты: `./gradlew testDebugUnitTest`.

Релизные сборки подписываются ключом из `android/keystore.properties` (его нет в репозитории:
`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); без этого файла используется
отладочный ключ, для своих сборок этого достаточно. GitHub Actions собирает APK и запускает тесты
при каждом пуше.

## Приватность

Данные входа хранятся в WebView приложения на вашем телефоне (у каждого аккаунта свой профиль).
У самого PickItUp! нет аналитики, трекеров и серверов: приложение обращается только к сайтам
самих маркетплейсов (они загружают свои скрипты, как в браузере) и передаёт код приложению Pebble
на том же телефоне. Любой, у кого есть ваш код, может забрать ваши заказы, поэтому не публикуйте
его скриншоты.

## Отказ от ответственности

PickItUp! — неофициальное приложение, оно не связано с Ozon и Wildberries и не одобрено ими.
«Ozon» и «Wildberries» — товарные знаки своих владельцев. Приложение пользуется их сайтами так же,
как браузер, от имени вошедшего пользователя; данные входа остаются на вашем телефоне.

## Участие в разработке

PickItUp! написан в основном с помощью ИИ (Claude Code) и развивается в связке с ИИ-ассистентом.

- Сообщения об ошибках и идеи в Issues приветствуются.
- Pull request'ы тоже, но это личный проект без формальных правил участия, и изменения могут
  не принять, если они расходятся с тем, что нужно автору.
- Код и архитектура рассчитаны на работу с ИИ: в [CLAUDE.md](CLAUDE.md) описаны контекст проекта,
  соглашения и правила, выученные на ошибках. Начинайте с него, с ИИ-ассистентом или без.

## Планы

- [ ] Другие маркетплейсы
- [x] Несколько аккаунтов на одном телефоне и переключение их кодов на часах (1.6)
- [x] Wildberries (1.6)
- [x] Утреннее обновление приходит ровно вовремя (1.5)
- [x] Вход в Ozon больше не слетает через несколько дней (1.5)
- [x] Никаких запросов к Ozon через VPN (1.5)

## Благодарности

- [Mamkin-Xakep](https://github.com/Mamkin-Xakep) за первоначальную идею приложения.

## Лицензия

[MIT](LICENSE) © 2026 Grapie. Иконки Material: Apache License 2.0 (Google).
В кнопках магазинов использованы шрифты Google Sans Flex и Roboto (SIL OFL 1.1); логотипы
GitHub, Pebble App Store и Rebble принадлежат их владельцам.
