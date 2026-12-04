# APK audit

Direct inspection of the three supplied APK ZIP archives and binary Android manifests.

| APK | Package | min SDK | target SDK | compile SDK | Resource entries | DEX files |
|---|---|---:|---:|---:|---:|---:|
| B561 | com.chinatsp.launcher | 28 | 31 | 31 | 1495 | 3 |
| WT Car | com.tinnove.carlauncher | 28 | 32 | 33 | 5990 | 2 |
| WT New | com.tinnove.launcher | 29 | 32 | 32 | 7313 | 5 |

All three declare android.uid.system as sharedUserId. A modified B561 APK cannot be assumed installable with an arbitrary signing key; original platform signing and system integration must be investigated. WT New requires at least API 29 according to its manifest; WT Car declares API 28 but runtime compatibility is untested.

B561 named layouts include activity_main.xml, activity_apps.xml, app_list_item.xml, activity_hicar.xml, activity_hicar2.xml and activity_hicar_surface.xml. It includes assets/fonts/din.ttf. WT New contains home_selected_switch.json, app_list_selected_switch.json, car_set_selected_switch.json and weather animation assets. WT Car and WT New do not expose conventional res/layout paths in the ZIP listing; resource table decoding is needed.

Plan: retain B561 package and behavior; map resource IDs and layouts before changing visual assets. Do not replace vehicle integrations or copy entire WT DEX files. No modified APK or runtime test exists yet. APK binaries are not published. Java is present; apktool, jadx, aapt and adb are not available in the current PATH.
