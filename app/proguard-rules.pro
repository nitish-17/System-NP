# Keep Navigation 3 typed root NavKey serializer without pinning unrelated navigation classes.
-keep,includedescriptorclasses class com.np.process.ui.navigation.ShellRootKey$$serializer { *; }
-keepclassmembers class com.np.process.ui.navigation.ShellRootKey {
    *** Companion;
}
-keepclasseswithmembers class com.np.process.ui.navigation.ShellRootKey {
    kotlinx.serialization.KSerializer serializer(...);
}
