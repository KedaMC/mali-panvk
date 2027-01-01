package org.spongepowered.asm.mixin.injection;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface ModifyVariable {
    String[] method();
    At at();
    boolean argsOnly() default false;
    int index() default -1;
    boolean remap() default true;
}
