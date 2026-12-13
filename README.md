<div align="center">

<img src="packages/reze_app/icons/128x128.png" alt="Reze" width="96" />

# Reze Launcher

A Minecraft launcher with pre-configured mods in one click.

[Download the latest release](https://github.com/abduallaf3-create/reze-launcher/releases/latest)

</div>

## Download

| Windows (x86_64 & ARM64) | macOS (Intel & Apple Silicon) | Linux (x86_64) |
|--------------------------|-------------------------------|----------------|
| Installer 🔄             | DMG 🔄                        | AppImage 🔄    |
|                          |                               | DEB            |
|                          |                               | RPM            |

> 🔄 = updates itself automatically

## Building from source

You need Rust 1.97 or newer.

```sh
cargo run --bin reze_app
```

On Linux you also need the system libraries listed in
[`.github/workflows/reze_release.yml`](.github/workflows/reze_release.yml) (step "Install system dependencies").

## Releasing

1. Add a change file: `knope document-change`
2. Run the **Reze Release Build** workflow from the Actions tab.
3. When it finishes, publish the draft release it created. Installed copies of Reze pick up the update from `latest.json` on that release.

Release builds need these repository secrets (Settings → Secrets and variables → Actions):

| Secret | Required | What it is |
|--------|----------|------------|
| `CARGO_PACKAGER_SIGN_PRIVATE_KEY` | Yes | Private key that signs updates (the app only installs updates signed with it) |
| `CARGO_PACKAGER_SIGN_PRIVATE_KEY_PASSWORD` | Yes | Password for that key |
| `SIGNPATH_API_TOKEN`, `SIGNPATH_ORGANIZATION_ID` | No | Windows code signing. Without them the installer is unsigned |
| `APPLE_CERTIFICATE`, `APPLE_CERTIFICATE_PASSWORD`, `KEYCHAIN_PASSWORD`, `APPLE_ID`, `APPLE_PASSWORD`, `APPLE_TEAM_ID` | No | macOS signing and notarization. Without them the app is unsigned |
| `SENTRY_AUTH_TOKEN` (+ `SENTRY_ORG`, `SENTRY_PROJECT` variables) | No | Uploads debug symbols to your own Sentry |

### Optional build-time settings

Set these as environment variables when building to plug in your own services:

| Variable | Effect |
|----------|--------|
| `REZE_SENTRY_DSN` | Turns on crash reporting to your Sentry project (off by default) |
| `REZE_DISCORD_CLIENT_ID` | Turns on Discord Rich Presence with your Discord app (off by default) |
| `REZE_MICROSOFT_CLIENT_ID` | Your own Azure app for Microsoft sign-in |
| `REZE_CURSEFORGE_API_KEY` | Your own CurseForge API key |

## Mods and versions

Reze runs on its own: it uses no Polyfrost or OneClient service.

- **Mods** download from [Modrinth](https://modrinth.com). Players pick the bundles they want during setup and can add any other mod from the built-in Modrinth browser.
- **Minecraft and mod loader files** come from Mojang and Modrinth's public metadata server.
- **Reze's version list and mod bundles** live in [`meta/`](meta) in this repository.

To change which Minecraft versions or mods Reze offers, edit [`meta/catalog.json`](meta/catalog.json) and push. The **Update Reze catalog** workflow rebuilds the bundles (it also runs weekly to pick up new mod releases). Required dependencies such as Fabric API are added automatically.

## Credits

Reze is based on [OneClient](https://github.com/Polyfrost/OneLauncher) by Polyfrost and contributors,
licensed under GPL-3.0. See [ATTRIBUTION.md](ATTRIBUTION.md).

---

<div dir="rtl">

## بالعربي

**Reze Launcher** لانشر ماينكرافت يجيك فيه المودز جاهزة بضغطة وحدة.

- **التحميل:** من [صفحة الإصدارات](https://github.com/abduallaf3-create/reze-launcher/releases/latest).
- **التحديثات:** البرنامج يحدّث نفسه من إصدارات هذا الريبو.
- **مستقل:** ما يستخدم أي سيرفر من OneClient أو Polyfrost. المودات من Modrinth، وكل شي مجاني.
- **تغيير المودات والإصدارات:** عدّل ملف `meta/catalog.json` وارفعه، والباقي يسويه GitHub تلقائياً.
- **إصدار نسخة جديدة:** شغّل workflow اسمه **Reze Release Build** من تبويب Actions، وبعدين انشر الـ draft release.

</div>
