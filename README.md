<div align="center">
  <h1 align="center">lumos-battery</h1>
  <br/>
  <p>
    <img src="./resources/icon.svg" alt="lumos-battery" height="100px">
  </p>
  <br/>

[![PRs welcome][badge-prs]](./CONTRIBUTING.md) [![MIT license][badge-licence]](./LICENSE) [![Sponsor][badge-sponsor]](#support-this-project)

</div>

---

Lumos battery is an Android app that shows the battery level of your Lumos Firefly Mini bike lights in a silent notification. It reads the level passively from the Bluetooth signal of the lights, and it never connects to them.

<img src="docs/screens.png" alt="The light list, the long-press menu and the battery notification">

## Features

- A silent notification, pinned on your phone, shows every one of your lights at a glance.
- For each light, you see whether it is on, its exact battery level and an estimate of the time left.
- It keeps working in the background, even with the screen off.
- An optional low battery alert warns you when a light drops below a threshold that you choose.
- A long press on a light lets you rename it or forget it.
- The app never connects to your lights, so it cannot change or disturb them.

## Install

There is no published APK yet, so for now the app is built from source. The steps are in [docs/build.md](docs/build.md). The app needs Android 12 or later, and it asks for the Bluetooth (nearby devices) and notification permissions the first time you open it.

## Documentation

- [Build and install](docs/build.md): build the app from source and put it on your phone.
- [How it works](docs/how-it-works.md): what the app does in the background and how the notification behaves.
- [Advert protocol](docs/advert-protocol.md): how the battery level is read from the Bluetooth signal of the lights.
- [Battery measurements](docs/battery-measurements.md): discharge measurements per mode.
- [Contributing](CONTRIBUTING.md): set up a development environment and send a pull request.

> This is an unofficial project. It is not affiliated with or endorsed by Lumos / LumenLabs, and "Lumos" is their trademark.

## Support this project

<p align="center">
  <a href="https://github.com/cedricdelpoux"><img src="https://images.weserv.nl/?url=github.com/cedricdelpoux.png&w=128&h=128&fit=cover&mask=circle" width="64" height="64" alt="Cédric Delpoux"></a>
</p>

<p align="center">
  Hi, I'm <a href="https://cedricdelpoux.fr/en">Cédric</a>.<br>
  Between my three kids, I maintain <a href="https://github.com/cedricdelpoux">open source projects</a> during my free time.<br>
  If my work is useful to you, a star, a one-time tip or a monthly sponsorship all help a lot.<br>
  Thank you very much!
</p>

<p align="center">
  <a href="https://thanks.dev/u/gh/cedricdelpoux"><img src="https://img.shields.io/badge/thanks.dev-000000?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyMCI%2BPHBhdGggZmlsbD0ibm9uZSIgc3Ryb2tlPSIjZmZmIiBzdHJva2Utd2lkdGg9IjIuNiIgZD0iTTkgMkM2IDIgNS41IDMgNS41IDUuNVY4QzUuNSA5LjMgNC41IDEwIDIgMTBDNC41IDEwIDUuNSAxMC43IDUuNSAxMlYxNC41QzUuNSAxNyA2IDE4IDkgMThNMTUgMkMxOCAyIDE4LjUgMyAxOC41IDUuNVY4QzE4LjUgOS4zIDE5LjUgMTAgMjIgMTBDMTkuNSAxMCAxOC41IDEwLjcgMTguNSAxMlYxNC41QzE4LjUgMTcgMTggMTggMTUgMTgiLz48L3N2Zz4%3D" alt="thanks.dev"></a>
  <a href="https://github.com/sponsors/cedricdelpoux"><img src="https://img.shields.io/badge/GitHub%20Sponsors-ea4aaa?style=for-the-badge&logo=githubsponsors&logoColor=white" alt="GitHub Sponsors"></a>
  <a href="https://ko-fi.com/cedricdelpoux"><img src="https://img.shields.io/badge/Ko--fi-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" alt="Ko-fi"></a>
  <a href="https://paypal.me/cedricdelpoux"><img src="https://img.shields.io/badge/PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white" alt="PayPal"></a>
</p>

[badge-licence]: https://img.shields.io/badge/license-MIT-blue.svg?style=flat-square
[badge-prs]: https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat-square
[badge-sponsor]: https://img.shields.io/badge/sponsor-%E2%99%A5-ea4aaa.svg?style=flat-square
