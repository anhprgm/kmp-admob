# ads-mobile-sdk pulls in WorkManager 2.7.0. Its rules are written in the old style ("-keep class X", no constructor): since AGP 9, R8
# no longer keeps default constructors implicitly, so it strips them, while WorkManager creates InputMerger via reflection. Without this rule
# every OneTimeWorkRequest fails, with only a log entry and no crash.
# Room (WorkDatabase) has the same problem, but ads-mobile-sdk 1.7.0 already ships a rule for it.
-keep class * extends androidx.work.InputMerger { <init>(); }
