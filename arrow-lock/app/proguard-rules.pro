# Arrow Lock has no reflection, serialization or JNI of its own; AndroidX and Compose ship
# their own consumer rules. Keep line numbers so Play Console crash reports stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
