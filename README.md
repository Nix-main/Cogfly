# Cogfly 

[![discord](https://img.shields.io/discord/879125729936298015?label=discord)](https://discord.gg/VDsg3HmWuB)
[![GitHub all releases](https://img.shields.io/github/downloads/nix-main/Cogfly/total)](https://github.com/nix-main/Cogfly/releases)

A cross-platform mod manager for [Hollow Knight: Silksong](https://hollowknightsilksong.com/). Currently only supports English.

## Usage
- Download the latest version [here](https://ambershadow.dev/cogfly/download)
- Select game path if not automatically found
  - Xbox Games users will need to change their file type to "All Files" in the file dialog if the game is not automatically found
    - They must also select a **non-exe** file in their game folder to avoid file permission issues
    - The game installs by default to `C:\XboxGames\Hollow Knight Silksong\Content`. If your game is installed here, it *should* auto-detect.
- Confirm profile path
- Create a profile (onboarding should guide you)
- Click the profile's icon to manage it and install mods to it
- Click 'Launch' to launch the modded profile

## Additional info
- If you rely on Steam controller compatability or would like to keep your save files, you can either:
  - Launch with steam enabled
  - Set `Launch With Steam` in `Settings` to true
- Linux users must have Zenity or Kdialog installed for file and folder pickers to work properly. Cogfly will fall back to manual input fields if neither is found.


## Contributions & Bug Reports
Contributions can be submitted here:    
https://github.com/nix-main/Cogfly/pulls    
All contributions must be written in either Java or Kotlin, as Cogfly is a Java program. It's preferred that pull requests do not add additional libraries/dependencies, but doing so does not immediately disqualify them.\
Please disclose usage of generative ai in pull requests.

Bug reports can be submitted here:  
https://github.com/nix-main/Cogfly/issues   
Please submit actual information about the bug experienced. Please also submit your log file. There is an "Open Logs Folder" button on the info page.

## Building
If you're just looking for a jar file, it can be found in the release artifacts.
The latest CI build can be retrieved from the workflow, but building manually is basic.

Windows:\
__To build Cogfly on Windows, you'll need both GCC and G++ in your PATH, as they are invoked to compile the Windows file dialog libraries.__\
`.\gradlew.bat clean shadowJar`

Unix/OSX:\
__To build a cross-platform jar that works on Windows, you'll need a Windows cross-compiler, such as MinGW-w64. If not using MinGW-w64, you'll need to modify `build.gradle.kts` to match your compiler's command. If you do not have this, the Windows file dialog libraries will be skipped.__\
`./gradlew clean shadowJar`

The output will be in __/build/libs__

## Repositories
### Debian-based/apt:
```shell
curl -fsSL https://apt.ambershadow.dev/repo.gpg -o cogfly.gpg
curl -fsSL https://apt.ambershadow.dev/cogfly.sources -o cogfly.sources
sudo install -Dm644 cogfly.sources /etc/apt/sources.list.d/cogfly.sources
sudo install -Dm644 cogfly.gpg /usr/share/keyrings/cogfly.gpg
```

### RPM/yum:
```shell
curl -fsSL https://rpm.ambershadow.dev/cogfly.repo -o cogfly.repo
sudo install -Dm644 cogfly.repo /etc/yum.repos.d/cogfly.repo
```

<details>
<summary><h3>Credits</h3></summary>

Nix herself very likely did anything not listed here.

- Art
    - [Jngo](https://github.com/jngo102) - Main icon on the info 
- Reese
    - [Slaurent](https://github.com/slaurent22) - Pictures of his lovely cat 
- Contributions
    - [Hien Ngo](https://github.com/hien-ngo29) 
      - RPM build in the workflow
      - Nicer info page icons
      - Fix dialog positions
    - [FabBeyond](https://github.com/FabBeyond) 
      - Profile icon switching
      - "Show installed mods on top" setting
      - Bug fixes
      - Hover Color Change & Profile Loading fixes
    - [jakobhellermann](https://github.com/jakobhellermann)
      - Fix game startup on macOS when arch or sh are shadowed
      - Improved error showcasing
      - Fix profile creation crash when no icon is selected
      - Fixed "Copy to Clipboard" text on error dialogs
    - [elijw](https://github.com/elijw)
      - Fixing [#35](https://github.com/Nix-main/Cogfly/issues/35)
      - Fixed an issue where profiles could be created before BepInEx was available
      - Cleaned up some swing UI behavior
    - [abus-sh](https://github.com/abus-sh)
      - Fixed [#55](https://github.com/Nix-main/Cogfly/issues/55)
      - Fixed [#18](https://github.com/Nix-main/Cogfly/issues/18)
</details>