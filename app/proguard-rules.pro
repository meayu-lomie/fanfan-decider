# Room / kotlinx.serialization 的反射入口不能裁：DAO 与 serializable 数据类会被生成代码按名字引用
-keep class com.meayu.fanfan.data.room.** { *; }
-keep class com.meayu.fanfan.data.backup.** { *; }
-keep class com.meayu.fanfan.data.update.** { *; }
-keep class kotlinx.serialization.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
