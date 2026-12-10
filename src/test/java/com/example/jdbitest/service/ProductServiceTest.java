package com.example.jdbitest.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.stream.Stream;

import com.example.jdbitest.repository.ProductRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository products;

    @InjectMocks
    private ProductService productService;

    @Captor
    private ArgumentCaptor<List<String>> patterns;

    static Stream<Arguments> wordSplitting() {
        return Stream.of(
                Arguments.of("pen", List.of("%pen%")),
                Arguments.of("foun pen", List.of("%foun%", "%pen%")),
                Arguments.of("  foun \t  pen  ", List.of("%foun%", "%pen%")),
                Arguments.of("", List.of()),
                Arguments.of("   ", List.of()));
    }

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @MethodSource("wordSplitting")
    void shouldTurnEachWordIntoAContainsPattern(String query, List<String> expected) {
        productService.searchByName(query);

        verify(products).findByNameLikeAll(patterns.capture());
        assertThat(patterns.getValue()).containsExactlyElementsOf(expected);
    }

    static Stream<Arguments> wildcardEscaping() {
        return Stream.of(
                Arguments.of("100%", "%100\\%%"),
                Arguments.of("a_b", "%a\\_b%"),
                Arguments.of("c:\\x", "%c:\\\\x%"),
                Arguments.of("\\%", "%\\\\\\%%"));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("wildcardEscaping")
    void shouldEscapeLikeWildcardsSoTheyMatchLiterally(String query, String expected) {
        productService.searchByName(query);

        verify(products).findByNameLikeAll(patterns.capture());
        assertThat(patterns.getValue()).containsExactly(expected);
    }
}
