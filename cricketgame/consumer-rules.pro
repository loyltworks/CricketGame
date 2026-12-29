# These rules are used by every app that uses this library.
# The navigation graph opens the screens by their class names, so the names must not change.
-keep class com.loyltworks.cricketgame.ui.** extends androidx.fragment.app.Fragment { <init>(); }
