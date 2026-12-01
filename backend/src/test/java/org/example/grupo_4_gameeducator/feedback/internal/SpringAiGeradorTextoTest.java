package org.example.grupo_4_gameeducator.feedback.internal;

import org.example.grupo_4_gameeducator.feedback.application.GeradorTextoIndisponivelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Adapter testado com o ChatClient do Spring AI mockado: nenhuma chamada real ao Gemini. */
class SpringAiGeradorTextoTest {

    private ChatClient chatClient;
    private ObjectProvider<ChatClient> provider;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        provider = mock(ObjectProvider.class);
    }

    private SpringAiGeradorTexto adapterComLlm() {
        when(provider.getIfAvailable()).thenReturn(chatClient);
        return new SpringAiGeradorTexto(provider, "gemini-3.8-flash");
    }

    @Test
    void enviaOPromptAoChatClientEDevolveOTextoSemEspacos() {
        when(chatClient.prompt().user("meu prompt").call().content()).thenReturn("  Bom trabalho.  ");

        var adapter = adapterComLlm();

        assertEquals("Bom trabalho.", adapter.gerar("meu prompt"));
        assertEquals("gemini-3.8-flash", adapter.modelo());
    }

    @Test
    void semChaveNaoHaChatClientEOAdapterFicaIndisponivel() {
        when(provider.getIfAvailable()).thenReturn(null);
        var adapter = new SpringAiGeradorTexto(provider, "gemini-3.8-flash");

        var ex = assertThrows(GeradorTextoIndisponivelException.class, () -> adapter.gerar("x"));
        assertTrue(ex.getMessage().contains("sem GEMINI_API_KEY"));
    }

    @Test
    void erroDoProvedorViraIndisponivel() {
        when(chatClient.prompt().user(anyString()).call().content())
                .thenThrow(new RuntimeException("503 UNAVAILABLE"));

        var ex = assertThrows(GeradorTextoIndisponivelException.class, () -> adapterComLlm().gerar("x"));
        assertEquals("LLM indisponivel: 503 UNAVAILABLE", ex.getMessage());
        assertNotNull(ex.getCause());
    }

    @Test
    void mensagemTrazACausaMaisInternaDoErro() {
        when(chatClient.prompt().user(anyString()).call().content()).thenThrow(new RuntimeException(
                "Failed to generate content", new IllegalStateException("404 NOT_FOUND models/gemini-x")));

        var ex = assertThrows(GeradorTextoIndisponivelException.class, () -> adapterComLlm().gerar("x"));
        assertEquals("LLM indisponivel: 404 NOT_FOUND models/gemini-x", ex.getMessage());
    }

    @Test
    void respostaNulaOuEmBrancoViraIndisponivel() {
        when(chatClient.prompt().user(anyString()).call().content()).thenReturn(null, "   ");
        var adapter = adapterComLlm();

        assertThrows(GeradorTextoIndisponivelException.class, () -> adapter.gerar("x"));
        assertThrows(GeradorTextoIndisponivelException.class, () -> adapter.gerar("x"));
    }
}
