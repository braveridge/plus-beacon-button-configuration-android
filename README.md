# plus-beacon-button-configuration-android

`plus-beacon-button-configuration-android` は、`+Beaconボタン`向けの Android サンプル設定アプリです。

+Beaconボタンを利用した Android アプリを開発する方向けに、NFC設定、Bluetooth® LE設定の実装例を提供します。

Google Playで公開されている「+Beaconボタン」アプリとは別物です。

NDEFコマンドの操作を中心に参考にしてください。

Bluetooth® LEの操作とiBeaconフォーマットの解釈は参考として設置してありますが、一般的なフォーマットに従った実装になります。

+Beaconボタンの仕様書を参照して、ご利用目的に合わせた機能の導入を推奨します。

## 主な機能

### NFCによる設定確認・変更

NFCを使用して、+Beaconボタンの設定確認・変更を行います。

使用しているAPI:

- [Android NFC](https://developer.android.com/develop/connectivity/nfc)
- [NDEF](https://developer.android.com/develop/connectivity/nfc/advanced-nfc)

対応しているNDEFコマンド:

- `RAB`: ビーコン設定の読み取り
- `WAB`: ビーコン設定の書き込み
- `WSS`: 動作状態を動作中に移行
- `WSE`: 動作状態を停止中に移行
- `WPC`: PINコード変更

### Bluetooth® LEによる設定確認・変更

Bluetooth® LEで +Beaconボタンに接続し、設定の確認・変更を行います。

使用しているAPI:

- [Android Bluetooth Low Energy](https://developer.android.com/develop/connectivity/bluetooth/ble/ble-overview)
- [Find BLE devices](https://developer.android.com/develop/connectivity/bluetooth/ble/find-ble-devices)
- [Connect to a GATT server](https://developer.android.com/develop/connectivity/bluetooth/ble/connect-gatt-server)

主な処理:

- +Beaconボタンのスキャン
- デバイスへの接続
- Pincode Characteristicへの送信
- 各Characteristicの読み取り
- UUID, MAJOR, MINOR, Advertising Interval, Advertising Time, TxPowerの書き込み

### iBeaconフォーマットの表示

Androidには、iOSのCoreLocation Rangingに相当する標準APIはありません。

このアプリではBluetooth® LEスキャン結果のManufacturer Dataを解釈し、iBeaconフォーマットとして表示します。

処理の流れ:

1. Bluetooth® LEスキャンを開始
2. +BeaconボタンのローカルNameを持つデバイスを検出
3. Manufacturer DataがiBeaconフォーマットの場合、UUID, MAJOR, MINORを表示
4. 同じ画面から対象デバイスへBluetooth® LE接続

## 対応環境

- Android 12以上
- compileSdk 36
- targetSdk 35
- minSdk 31
- [Android Gradle Plugin](https://developer.android.com/build) 8.10.1
- [Kotlin](https://kotlinlang.org/) 2.0.21
- [Jetpack Compose](https://developer.android.com/compose) BOM 2026.05.01
- [Android Studio](https://developer.android.com/studio) 最新安定版を推奨
- +Beaconボタン（その他の+Beaconシリーズ製品には対応していません）

## 主な依存関係

- [Android Gradle Plugin](https://developer.android.com/build)
- [Kotlin Gradle Plugin](https://kotlinlang.org/docs/gradle-configure-project.html)
- [AndroidX Core](https://developer.android.com/jetpack/androidx/releases/core)
- [AndroidX Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle)
- [AndroidX Activity Compose](https://developer.android.com/jetpack/androidx/releases/activity)
- [Jetpack Compose BOM](https://developer.android.com/develop/ui/compose/bom)
- [Material 3 for Compose](https://developer.android.com/develop/ui/compose/designsystems/material3)
- [AndroidX GitHub](https://github.com/androidx/androidx)

## プロジェクト構成

```text
app/
features/
nfc/
bluetooth/
shared/
ui/
```

## 注意事項

### PINコード

初期PINコードを変更した場合、必ず変更後のPINコードを記憶しておいてください。

PINコードを忘れた場合、NFCコマンドの実行およびBluetooth接続ができなくなります。

### 工場出荷時の動作状態

工場出荷時のビーコンは、動作状態が「停止中」になっています。

Bluetoothの電波を発信するには、動作状態を「動作中」に変更してください。

### AndroidとiOSの違い

iOS版では、iBeacon探索にCoreLocationを使用しています。

Android版ではCoreLocation相当の標準APIがないため、Bluetooth® LEスキャン結果からiBeaconフォーマットを解釈して表示します。

そのため、Android版の画面構成はNFCとBluetooth® LEを中心にしています。


## OSSとしての位置づけ

このリポジトリは、+Beaconボタンを購入された方が Android アプリを作成する際のサポート用サンプルアプリです。

MITライセンスに基づき、実装を自由にコピーして自社アプリへ移植できます。

## サポート

[問い合わせ](https://www.braveridge.com/contact/)

[製品ページ](https://www.braveridge.com/product/plus_beacon_button)

## ライセンス

MIT License
