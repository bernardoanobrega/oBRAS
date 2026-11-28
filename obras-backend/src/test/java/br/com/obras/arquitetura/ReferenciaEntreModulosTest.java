package br.com.obras.arquitetura;

import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.core.type.filter.RegexPatternTypeFilter;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ADR-21 e ADR-22 como teste: a regra fica verificada pelo código, não pela memória de
 * quem mantém o projeto.
 * <ul>
 *   <li>Uma entidade só referencia entidades do mesmo pacote raiz (br.com.obras.&lt;modulo&gt;);
 *       de outro módulo, guarda só o id.</li>
 *   <li>Ports em shared.port não recebem nem devolvem entidades.</li>
 * </ul>
 * Exceção registrada (ADR-22): {@code auditoria.domain.Auditavel}, o shared kernel.
 */
class ReferenciaEntreModulosTest {
    private static final String BASE = "br.com.obras";
    private static final Set<String> SHARED_KERNEL = Set.of("br.com.obras.auditoria.domain.Auditavel");

    @Test
    void entidadeNaoReferenciaEntidadeDeOutroModulo() {
        List<String> violacoes = new ArrayList<>();
        List<Class<?>> entidades = entidades();
        assertFalse(entidades.isEmpty(), "o scanner precisa achar as entidades");

        for (Class<?> entidade : entidades) {
            for (Field campo : entidade.getDeclaredFields()) {
                for (Class<?> tipo : tiposDe(campo.getGenericType())) {
                    if (ehEntidadeDeOutroModulo(entidade, tipo)) {
                        violacoes.add(entidade.getSimpleName() + "." + campo.getName() + " -> " + tipo.getName());
                    }
                }
            }
        }
        assertTrue(violacoes.isEmpty(), "Entre módulos, guarde só o id (ADR-21): " + violacoes);
    }

    @Test
    void portsDoSharedNaoExpoemEntidades() {
        List<String> violacoes = new ArrayList<>();
        List<Class<?>> ports = classes(BASE + ".shared.port");
        assertFalse(ports.isEmpty(), "o scanner precisa achar os ports");

        for (Class<?> port : ports) {
            for (Method m : port.getDeclaredMethods()) {
                Stream.concat(Stream.of(m.getGenericReturnType()), Stream.of(m.getGenericParameterTypes()))
                        .flatMap(t -> tiposDe(t).stream())
                        .filter(t -> t.isAnnotationPresent(Entity.class) && !SHARED_KERNEL.contains(t.getName()))
                        .forEach(t -> violacoes.add(port.getSimpleName() + "#" + m.getName() + " -> " + t.getName()));
            }
        }
        assertTrue(violacoes.isEmpty(), "Ports falam em records, não em entidades (ADR-22): " + violacoes);
    }

    private static boolean ehEntidadeDeOutroModulo(Class<?> dono, Class<?> tipo) {
        return tipo.isAnnotationPresent(Entity.class)
                && !SHARED_KERNEL.contains(tipo.getName())
                && !modulo(dono).equals(modulo(tipo));
    }

    /** "br.com.obras.diario.domain.Ocorrencia" vira "diario". */
    private static String modulo(Class<?> c) {
        return c.getName().substring(BASE.length() + 1).split("\\.")[0];
    }

    /** O tipo e, se for genérico (List, Set, Optional, Map), os argumentos dele. */
    private static List<Class<?>> tiposDe(Type t) {
        List<Class<?>> tipos = new ArrayList<>();
        if (t instanceof Class<?> c) {
            tipos.add(c);
        } else if (t instanceof ParameterizedType p) {
            tipos.addAll(tiposDe(p.getRawType()));
            for (Type arg : p.getActualTypeArguments()) tipos.addAll(tiposDe(arg));
        }
        return tipos;
    }

    private static List<Class<?>> entidades() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        return carregar(scanner.findCandidateComponents(BASE));
    }

    /** Todas as classes e interfaces do pacote (os ports são interfaces). */
    private static List<Class<?>> classes(String pacote) {
        var scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(AnnotatedBeanDefinition def) {
                return true;
            }
        };
        scanner.addIncludeFilter(new RegexPatternTypeFilter(Pattern.compile(".*")));
        return carregar(scanner.findCandidateComponents(pacote));
    }

    private static List<Class<?>> carregar(Set<BeanDefinition> defs) {
        return defs.stream().<Class<?>>map(d -> {
            try {
                return Class.forName(d.getBeanClassName());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }).toList();
    }
}
