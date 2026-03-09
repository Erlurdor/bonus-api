package github.erlurdor.system;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 02.03.2026 22:23
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Constant {
    public static final String BEARER_PREFIX = "Bearer ";

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Url {
        public static final String API = "/api";

        @NoArgsConstructor(access = AccessLevel.PRIVATE)
        public static final class Bonus {
            public static final String BONUS = API + "/bonus";
            public static final String AUTH = API + "/auth";
        }
    }
}
