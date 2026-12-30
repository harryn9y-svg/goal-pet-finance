# Add project specific ProGuard rules here.

# Keep Room / backup enum types and their reflection-accessed methods
-keepclassmembers enum com.goalpet.finance.data.local.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep enum com.goalpet.finance.data.local.** { *; }

# Keep Room joined projection used by GoalDao
-keep class com.goalpet.finance.data.local.GoalWithBalance { *; }
