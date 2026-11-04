# 에뮬레이터 스크린샷 갤러리

디버그 빌드를 설치하면 앱 목록에 **NextUp Screenshots** 아이콘이 추가됩니다.
아이콘을 열고 원하는 화면을 선택한 뒤 에뮬레이터의 카메라 버튼으로 촬영하세요.
Android 뒤로 가기로 메뉴에 돌아옵니다. 촬영 화면에는 디버그 버튼이나 배너가 붙지 않습니다.

```powershell
.\gradlew.bat assembleDebug
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n lab.p4c.nextup/lab.p4c.nextup.debug.screenshot.ScreenshotGalleryActivity
```

## 촬영 가능한 화면

| `screen` 값 | 화면 |
| --- | --- |
| `main` | 메인: 오후 8시 35분, 다음 날 오전 7시 30분 알람까지 10시간 55분 |
| `ringing` | 알람 울림 UI: 소리·진동 없이 표시 |
| `edit` | 알람 수정: 시간, 이름, 볼륨 등 UI 조작 가능 |
| `blocked` | 차단: 음성 해제 대기 |
| `listening` | 음성 해제 중: 부분 인식 강조와 Listening 상태 고정 |
| `unlocked` | 해제 완료: 문장 전체 인식, Continue 버튼 |
| `survey` | 설문: 샘플 답변과 Previous / Next / Submit |
| `block-targets` | 차단 앱 선택: 샘플 사용 시간, 앱 검색·선택 가능, 저장 없이 메뉴로 복귀 |

차단 화면의 마이크를 누르면 인식 중 화면으로, 정지를 누르면 해제 완료 화면으로
바뀝니다. 자동으로 넘어가지 않으므로 촬영 시점을 기다릴 수 있습니다.
Continue는 갤러리 메뉴로 돌아옵니다. 알람 해제 슬라이더는 차단 화면으로 연결됩니다.

설문은 메뉴에서 문항별로 바로 열거나 Previous / Next로 이동할 수 있습니다.
선택 항목: `MissedReason`, `SleepTime`, `SleepQuality`, `ProductivityScore`,
`GoalAchievement`, `NextGoal`. Submit과 알람 Save는 메뉴로 돌아오며 데이터를 저장하지 않습니다.

차단 앱 선택 화면은 설치된 앱의 아이콘과 샘플 사용 시간을 표시합니다.
YouTube와 Chrome이 선택된 상태로 시작하며, 검색과 토글을 조작할 수 있습니다.
Save는 실제 차단 앱 설정을 바꾸지 않고 메뉴로 돌아옵니다.

## 화면별 상태바 시간

촬영 갤러리는 화면에 들어갈 때 상태바 시계를 다음과 같이 고정합니다.

| 화면 | 상태바 시간 |
| --- | --- |
| 알람 울림 | 오전 7:30 |
| 차단 대기 · 음성 인식 중 · Continue | 오전 7:32 |
| 메인 · 알람 수정 · 차단 앱 선택 | 오후 8:35 |
| 모든 설문 문항 | 오후 9:02 |

메인의 현재 시각과 다음 알람까지 남은 시간도 같은 샘플 시각을 기준으로 계산합니다.
Android의 [SystemUI 데모 모드](https://android.googlesource.com/platform/frameworks/base/+/5ffdbdd53da7f0bc3847a5b4b2e63ac63a80670a/packages/SystemUI/docs/demo_mode.md)를
사용하므로 실제 기기 시각은 변경하지 않습니다. 메뉴로 돌아오거나 앱을 벗어나면 현재 시각으로 복원됩니다.

상태바 시간을 자동으로 바꾸려면 새 디버그 APK 설치 후 기기에서 한 번만 다음 설정을 실행하세요.
일괄 촬영 스크립트는 이 설정을 자동으로 적용합니다.

```powershell
adb -s emulator-5556 shell settings put global sysui_demo_allowed 1
adb -s emulator-5556 shell pm grant lab.p4c.nextup android.permission.DUMP
adb -s emulator-5556 shell pm grant lab.p4c.nextup android.permission.WRITE_SECURE_SETTINGS
```

이후에는 앱 목록의 NextUp Screenshots에서 직접 화면을 선택해도 상태바 시간이 바뀝니다.
이 권한과 시간 제어 코드는 디버그 빌드에만 포함됩니다.

## 화면 바로 열기

```powershell
adb shell am start --activity-clear-top -n lab.p4c.nextup/lab.p4c.nextup.debug.screenshot.ScreenshotGalleryActivity --es screen listening
adb shell am start --activity-clear-top -n lab.p4c.nextup/lab.p4c.nextup.debug.screenshot.ScreenshotGalleryActivity --es screen survey --es survey_step SleepQuality
```

## 화면별 PNG 일괄 저장

빌드 설치 후 다음 스크립트로 8개 화면을 각각 기기 해상도의 PNG로 저장할 수 있습니다.
출력 기본 경로는 Git에서 제외되는 `captures/screenshots/`입니다.

```powershell
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5554
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5554 -Scene listening,unlocked
.\scripts\Capture-ScreenshotGallery.ps1 -Scene survey -SurveyStep SleepQuality
```

저사양 에뮬레이터에서 렌더링이 늦으면 `-RenderDelayMs 3000`을 추가하세요.
여러 기기가 연결되어 있으면 `-Serial`을 지정하세요.

## Small Phone에서 촬영

`Small_Phone_API_35`는 Android 15, 720×1280 (16:9), 320 dpi 기본 설정으로
사용할 수 있습니다. 현재 연결된 기기의 시리얼은 `adb devices -l`로 확인하세요.

```powershell
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5556 -OutputDirectory .\captures\small-phone
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5556 -Scene survey -SurveyStep NextGoal -OutputDirectory .\captures\small-phone
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5556 -Scene block-targets -OutputDirectory .\captures\small-phone
```

차단 안내 묶음은 하단 버튼 영역을 제외한 나머지 공간의 세로 중앙에 배치됩니다.
마이크·Continue 버튼은 별도 하단 공간을 사용합니다.
긴 문장이나 큰 글꼴로 안내가 화면 높이를 넘으면 안내 영역을 스크롤할 수 있습니다.

## 짧은 화면 비율로 촬영

기존 촬영 기기는 **Pixel_4_API_30 (Android 11)**이며 원래 해상도는
1080×2280 (19:9), 밀도는 440 dpi입니다. 16:9로 촬영하려면 다음처럼
에뮬레이터의 표시 해상도를 1080×1920, 밀도를 400 dpi로 조정하세요.
낮은 화면에서도 차단 안내와 버튼이 겹치지 않도록 앱에 충분한 논리적 공간을 줍니다.
PNG를 자르거나 늘리지 않고
앱이 해당 화면 크기로 다시 배치됩니다. 이 설정은 에뮬레이터에 유지됩니다.

```powershell
adb -s emulator-5554 shell wm size 1080x1920
adb -s emulator-5554 shell wm density 400
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5554 -OutputDirectory .\captures\screenshots-16x9
.\scripts\Capture-ScreenshotGallery.ps1 -Serial emulator-5554 -Scene survey -SurveyStep NextGoal -OutputDirectory .\captures\screenshots-16x9
```

다음날 목표 입력 샘플은 차단 화면과 동일한
`I will finish reading one chapter of my book today.` 문장입니다.

원래 표시 해상도로 돌아가려면 다음 명령을 사용하세요.

```powershell
adb -s emulator-5554 shell wm size reset
adb -s emulator-5554 shell wm density reset
```

## 구현 범위

- 실제 메인·알람 울림·알람 수정·차단·차단 앱 선택·설문 UI 컴포넌트를 재사용합니다.
- 갤러리는 ViewModel, 저장소, 알람 재생 서비스, 접근성 서비스, SpeechRecognizer를 생성하지 않습니다.
- 화면 데이터와 시각은 고정된 샘플입니다. 권한, 로그인, 실험 참가 정보가 없어도 열립니다.
- 갤러리 조작은 실제 알람 예약, 차단 해제, 설문 제출이나 텔레메트리 이벤트를 발생시키지 않습니다.
  앱 자체의 기존 Application 초기화 작업은 디버그 앱을 실행할 때와 동일하게 수행됩니다.
- 진입 Activity와 갤러리 코드는 `src/debug`에만 있으므로 릴리스 빌드에는 포함되지 않습니다.
