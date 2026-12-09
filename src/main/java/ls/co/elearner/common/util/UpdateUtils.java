package ls.co.elearner.common.util;

import java.util.function.Consumer;

public final class UpdateUtils {

    private UpdateUtils() {
    }

    public static <T> void setIfPresent(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }
}
