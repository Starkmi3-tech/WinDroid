# Known issues

State of 0.7.6. "Tested" means virtual machines with Android 12 and 16 unless a phone is named.

## Will not work

- **Online services of Microsoft** that have been shut down for this Windows (including Microsoft Store downloads and sign-in;
  all 28 preinstalled Store apps open locally, and Word, Excel, and PowerPoint create and edit local documents offline as of 0.7.6,
  while OneNote and features requiring retired online endpoints still ask for sign-in and will not connect).
- **Phones with memory pages of 16 KB.** Windows' programs are made for pages of 4 KB.
- **Telephony, SMS, Bluetooth, NFC**: not goals (Phone opens with a virtual no-SIM line).

## Phones

- Almost all testing is done in virtual machines. A Galaxy S26 with Android 17 reaches Start; Camera+ failed there with 80004005 in
  0.7 and was repaired in 0.7.1, which has not been confirmed on that phone yet.
- **Android ends an app's child processes beyond 32**, and Windows with them. Turn on *Disable child process restrictions* in the
  developer options; the app leads there. Without it WinDroid keeps its processes few, and closes apps in the background sooner.
- Android 12, and some phones with 13, have no switch for that; it takes a command over adb, which the app shows.
- The picture is always 1440x2560, the only size that this Windows has pictures for, and is scaled to the screen, with black
  borders. *Fill the screen* (page *System* of the app's settings) stretches it over them, which changes its proportions.

## Windows

- **Sound** starts with the second start of Windows; the app says so after the first setup. There is no recording.
- **Wi-Fi**: Windows uses the phone's connection. Its Wi-Fi page is empty, and networks are chosen in Android.
- **Camera**: Camera+ takes pictures. Windows' own Camera does so in virtual machines; on a Galaxy S26 it ended by itself, for a file that
  images up to 0.7.5 lack, and the repair has not been confirmed there yet. There is no video. Windows' own stores a photo taken with the
  phone upright lying on its side, as Windows does not learn how the phone is held; Camera+ turns it. Windows' privacy switch for the camera stops
  ordinary apps, not ones that try to get around it.
- **The GPU draws Start only if you turn it on** (page *Log* of the app), and has never been tried on a phone.
- **ARM32 programs** start slower than ARM64 ones (3.9 s against 1.1 s for the same small app) and take about three times the memory.
- **A setup that was cut off** is put back or completed at the next start. Afterwards two or three old link types
  (such as `ms-cortana:`) can be missing.
- Our own apps need Windows' **developer mode**, which WinDroid turns on once, after Windows' own apps are installed. If you turn it
  off in Settings, they do not open until it is on again.
- Settings → System → About → More info shows meaningless characters for MEID and IMEI: there is no modem to ask.
- File Explorer lists the marks of downloaded or shared files (`….jpg:Zone.Identifier`) as files of their own.
- Browser+ is as old as this Windows: on new pages small icons can be grey squares.
- SmartScreen of this Windows sends the addresses of opened web pages to Microsoft and has no switch.
- Every installation has the same machine identity and the same boot key for its account database.

## Reporting

Use the [bug form](../../issues/new/choose). The log is behind *Log* at the top right of the app; it can hold names of files and
apps, so look through it before you attach it.
