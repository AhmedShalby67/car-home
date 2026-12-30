# Car Home

A home screen for an Android head unit: your car on the road, with its speed and the speed limit. Made for a 1280×720 screen, in Arabic and English.

![Scenes](preview.png)

- The sky follows the real sun, and the landmarks follow the emirate you are in, without internet.
- The car is a real 3D model, seen from behind. It turns with the road, in the colour you choose.
- CarPlay (through [DiPlay](https://github.com/shihabal3amri/DiPlay)), three shortcuts and all apps are one tap away.
- With [Speed Limit](https://github.com/AhmedShalby67/speed-limit-uae) installed, it also shows the limit of the road and the length of the trip.
- When the head unit is online and a newer version is here, it offers to update.
- **Settings** has the language, the colour of the car, its Sharjah number plate, the default home and the version. The plate is typed on the head unit and stays there.

## Install

Download `CarHome.apk` from [Releases](../../releases/latest), open it on the head unit (Android 8 or later), press the home key and choose Car Home.

## Privacy

Your position never leaves the head unit. The app goes online only to this repository, for new versions.

## Build

`./build.sh` needs a JDK 17, the Android SDK (build-tools 34, platform 29) and a signing key; no Gradle.

The car is made from “[2012 Kia Picanto](https://sketchfab.com/3d-models/2012-kia-picanto-9786de51f22741f38e7bdc5a0e19bc25)” by tonielpro520,
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), recoloured and rendered with `tools/build_car.sh`. The model itself is not in this repository.

Borders © OpenStreetMap contributors, available under the [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/).
Not affiliated with Kia, Apple, Google or DiPlay. Limits can be wrong: the road sign always wins.
