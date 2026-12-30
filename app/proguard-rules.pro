# Ink & Verse R8 rules.
#
# The app has no reflection, no JSON/Gson-style serialization, and no
# class-name-based lookup: backup is a hand-rolled codec over explicit
# strings, and Room/DataStore/Compose ship their own consumer rules.
# So there is deliberately almost nothing to keep here — if a future
# feature adds reflection, its keep rules land with that feature.
#
# Keep line numbers so a stack trace from the release build still
# points at the real line.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
