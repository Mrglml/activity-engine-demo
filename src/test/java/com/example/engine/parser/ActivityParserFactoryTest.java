package com.example.engine.parser;

import com.example.engine.parser.impl.ComboDiscountParser;
import com.example.engine.parser.impl.ComboParser;
import com.example.engine.parser.impl.FullAmountParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 解析器路由的三条核心规则：子类型优先、活动类型兜底、找不到就报错。
 */
@SpringBootTest
class ActivityParserFactoryTest {

    @Autowired
    private ActivityParserFactory parserFactory;

    @Test
    @DisplayName("子类型优先：6002 下的子类型 2 命中组合折扣解析器")
    void shouldHitSubTypeParserFirst() {
        IActivityDataParser parser = parserFactory.getParser((short) 6002, (short) 2);
        assertTrue(parser instanceof ComboDiscountParser,
                "实际命中：" + parser.getClass().getSimpleName());
    }

    @Test
    @DisplayName("活动类型兜底：6002 下的子类型 1 没有专属解析器，回退到按类型注册的实现")
    void shouldFallbackToTypeParser() {
        IActivityDataParser parser = parserFactory.getParser((short) 6002, (short) 1);
        assertTrue(parser instanceof ComboParser,
                "实际命中：" + parser.getClass().getSimpleName());
    }

    @Test
    @DisplayName("按类型注册：满额减免直接命中 5001")
    void shouldHitTypeParser() {
        IActivityDataParser parser = parserFactory.getParser((short) 5001, (short) 0);
        assertTrue(parser instanceof FullAmountParser);
    }

    @Test
    @DisplayName("没有解析器时明确报错，而不是静默返回 null 让上层 NPE")
    void shouldThrowWhenParserMissing() {
        assertThrows(IllegalArgumentException.class,
                () -> parserFactory.getParser((short) 9999, (short) 0));
    }
}
