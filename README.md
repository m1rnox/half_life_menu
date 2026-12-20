# Half-Life Menu (Fabric, Minecraft 26.1.2)

- Экран загрузки Mojang заменён на чёрный с тонкой полоской прогресса.
- Заставка при запуске (улучшенное качество, 2x) (как в видео) + звук; Esc пропускает заставку.
- Тёмное минималистичное меню слева: SINGLEPLAYER / MULTIPLAYER / MODS / OPTIONS / QUIT.
- MODS открывает Mod Menu, если он установлен, иначе встроенный список модов.

Сборка: GitHub Actions сам делает кадры заставки из tools/intro.mp4 (tools/make_intro.py), потом собирает мод -> артефакт `hl-menu-mod`.
Шрифт Barlow — SIL Open Font License (FONT_LICENSE_OFL.txt).
