/*
 * ======================================================================
 * FILE: InMemoryJpa.java
 * TEST SUPPORT ONLY - not used when the real app runs. A fake in-memory database so the
 * API tests can run on any machine without MySQL. Every Spring Data repository gets a
 * dynamic proxy that implements save/findById/findAll/delete and understands derived
 * query method names (findBy..., existsBy..., countBy..., OrderBy...).
 * ======================================================================
 */
package in.lnmiit.grantflow.support;

import jakarta.persistence.*;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ResolvableType;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TEST SUPPORT ONLY. An in-memory stand-in for the database so the complete application (security,
 * controllers, services, domain model) can be exercised end-to-end without a MySQL server.
 * <p>
 * Every Spring Data repository interface in the project gets a dynamic proxy that understands the standard
 * JpaRepository methods and interprets derived query method names (findBy..., existsBy..., countBy...,
 * OrderBy..., In / Not / After / LessThanEqual / IgnoreCase / True / False). The few @Query methods are
 * implemented by hand. Cascades are emulated by registering every entity reachable from a stored entity
 * through a cascading relationship whenever a transaction commits.
 */
public final class InMemoryJpa {

    /** root entity class -> (id -> entity) */
    private static final Map<Class<?>, Map<Object, Object>> STORE = new ConcurrentHashMap<>();

    /** Utility class: never instantiated. */
    private InMemoryJpa() {
    }

    /** Empties the in-memory store. */
    public static void clear() {
        STORE.clear();
    }

    // ------------------------------------------------------------------ registration with Spring

    /** Registers a proxy bean for each repository interface under in.lnmiit.grantflow. */
    public static class Registrar implements BeanDefinitionRegistryPostProcessor {
        /** Finds every repository interface in the project and registers a proxy bean for it. */
        @Override
        public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) throws BeansException {
            ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
                @Override
                protected boolean isCandidateComponent(org.springframework.beans.factory.annotation.AnnotatedBeanDefinition bd) {
                    return bd.getMetadata().isInterface();
                }
            };
            scanner.addIncludeFilter(new AssignableTypeFilter(JpaRepository.class));
            for (var bd : scanner.findCandidateComponents("in.lnmiit.grantflow")) {
                try {
                    Class<?> repoType = Class.forName(bd.getBeanClassName());
                    RootBeanDefinition def = new RootBeanDefinition();
                    def.setTargetType(repoType);
                    def.setBeanClass(repoType);
                    def.setInstanceSupplier(() -> create(repoType));
                    registry.registerBeanDefinition(Introspector.decapitalize(repoType.getSimpleName()), def);
                } catch (ClassNotFoundException e) {
                    throw new IllegalStateException(e);
                }
            }
        }

        /** Not needed; required by the interface. */
        @Override
        public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        }
    }

    private static final class Introspector {
        /** Turns a class name into a bean name ("UserRepository" -> "userRepository"). */
        static String decapitalize(String s) {
            return Character.toLowerCase(s.charAt(0)) + s.substring(1);
        }
    }

    /** A transaction manager whose commit runs the cascade emulation. */
    public static class TxManager extends AbstractPlatformTransactionManager {
        /** Fake transaction object. */
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        /** Transaction start: nothing to do in memory. */
        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
        }

        /** On commit: store entities reachable through cascading relationships (like JPA flush). */
        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            cascadeAll();
        }

        /** On rollback: nothing is undone (good enough for tests). */
        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            // no undo log: tests only rely on rejected operations failing before they mutate state
        }
    }

    // ------------------------------------------------------------------ repository proxy

    /** Creates the dynamic proxy that implements a repository interface. */
    @SuppressWarnings("unchecked")
    static <R> R create(Class<R> repoType) {
        Class<?> domain = ResolvableType.forClass(repoType).as(JpaRepository.class).getGeneric(0).resolve();
        return (R) Proxy.newProxyInstance(repoType.getClassLoader(), new Class[]{repoType},
                (proxy, m, args) -> invoke(repoType, domain, m, args == null ? new Object[0] : args));
    }

    /** Handles one repository method call (standard JpaRepository methods or derived queries). */
    private static Object invoke(Class<?> repoType, Class<?> domain, Method m, Object[] args) {
        String name = m.getName();
        switch (name) {
            case "toString":
                return "InMemoryRepository<" + domain.getSimpleName() + ">";
            case "hashCode":
                return System.identityHashCode(repoType);
            case "equals":
                return false;
            case "save":
            case "saveAndFlush":
                return save(args[0]);
            case "saveAll": {
                List<Object> out = new ArrayList<>();
                for (Object o : (Iterable<?>) args[0]) out.add(save(o));
                return out;
            }
            case "findById":
                return Optional.ofNullable(byId(domain, args[0]));
            case "getReferenceById":
            case "getById":
                return byId(domain, args[0]);
            case "existsById":
                return byId(domain, args[0]) != null;
            case "count":
                if (args.length == 0) return (long) all(domain).size();
                break;
            case "delete":
                remove(args[0]);
                return null;
            case "deleteById":
                Optional.ofNullable(byId(domain, args[0])).ifPresent(InMemoryJpa::remove);
                return null;
            case "flush":
                cascadeAll();
                return null;
            case "findAll":
                if (args.length == 0) return all(domain);
                if (args[0] instanceof Sort sort) {
                    List<Object> list = all(domain);
                    List<String[]> orders = new ArrayList<>();
                    sort.forEach(o -> orders.add(new String[]{o.getProperty(), o.getDirection().isAscending() ? "Asc" : "Desc"}));
                    sortBy(list, orders);
                    return list;
                }
                break;
            default:
        }
        if (m.isAnnotationPresent(Query.class)) {
            return customQuery(domain, m, args);
        }
        return derived(domain, m, args);
    }

    // ------------------------------------------------------------------ @Query methods (hand-written)

    /** Hand-written versions of the few @Query methods (search, markAllRead, lockByName...). */
    private static Object customQuery(Class<?> domain, Method m, Object[] args) {
        switch (m.getName()) {
            case "lockByName":
                return Optional.ofNullable(byId(domain, args[0]));
            case "search": { // ApplicationRepository.search(status, callId)
                List<Object> out = new ArrayList<>();
                for (Object o : all(domain)) {
                    Object status = get(o, "status");
                    if ("DRAFT".equals(String.valueOf(status))) continue;
                    if (args[0] != null && !args[0].equals(status)) continue;
                    if (args[1] != null && !args[1].equals(get(get(o, "grantCall"), "callId"))) continue;
                    out.add(o);
                }
                sortBy(out, List.<String[]>of(new String[]{"submissionDate", "Desc"}));
                return out;
            }
            case "markAllRead": {
                int n = 0;
                for (Object o : all(domain)) {
                    if (args[0].equals(get(get(o, "recipient"), "userId")) && Boolean.FALSE.equals(get(o, "isRead"))) {
                        set(o, "isRead", true);
                        n++;
                    }
                }
                return n;
            }
            case "deleteAllForUser":
                for (Object o : all(domain)) {
                    if (args[0].equals(get(get(o, "recipient"), "userId"))) remove(o);
                }
                return null;
            default:
                throw new UnsupportedOperationException("In-memory @Query not implemented: " + m);
        }
    }

    // ------------------------------------------------------------------ derived queries

    private static final Pattern HEAD = Pattern.compile("^(find|exists|count|delete)(First|Top\\d+)?(?:All)?By(.*)$");

    /** Interprets a derived query method name and filters / sorts / limits the stored entities. */
    private static Object derived(Class<?> domain, Method m, Object[] args) {
        Matcher h = HEAD.matcher(m.getName());
        if (!h.matches()) throw new UnsupportedOperationException("In-memory query not supported: " + m);
        String verb = h.group(1);
        String limitPart = h.group(2);
        String rest = h.group(3);

        String orderPart = null;
        int ob = rest.indexOf("OrderBy");
        if (ob >= 0) {
            orderPart = rest.substring(ob + 7);
            rest = rest.substring(0, ob);
        }

        List<Object> result = new ArrayList<>();
        List<String> conditions = rest.isEmpty() ? List.of() : Arrays.asList(rest.split("And(?=[A-Z])"));
        for (Object o : all(domain)) {
            int argIdx = 0;
            boolean ok = true;
            for (String c : conditions) {
                Cond cond = Cond.parse(c);
                Object value = cond.needsArg() ? args[argIdx++] : null;
                if (!cond.test(path(o, cond.path), value)) {
                    ok = false;
                    break;
                }
            }
            if (ok) result.add(o);
        }
        if (orderPart != null) {
            List<String[]> orders = new ArrayList<>();
            Matcher om = Pattern.compile("([A-Za-z_]+?)(Asc|Desc)").matcher(orderPart);
            while (om.find()) orders.add(new String[]{Character.toLowerCase(om.group(1).charAt(0)) + om.group(1).substring(1), om.group(2)});
            sortBy(result, orders);
        }
        if (limitPart != null) {
            int limit = limitPart.equals("First") ? 1 : Integer.parseInt(limitPart.substring(3));
            result = new ArrayList<>(result.subList(0, Math.min(limit, result.size())));
        }

        switch (verb) {
            case "exists":
                return !result.isEmpty();
            case "count":
                return (long) result.size();
            case "delete":
                result.forEach(InMemoryJpa::remove);
                return null;
            default:
        }
        Class<?> rt = m.getReturnType();
        if (rt == Optional.class) return result.stream().findFirst();
        if (Collection.class.isAssignableFrom(rt)) return result;
        return result.isEmpty() ? null : result.get(0);
    }

    /** One condition of a derived query, e.g. "applicant.userId" with operator "=". */
    private record Cond(String path, String op) {
        static final String[] OPS = {"LessThanEqual", "GreaterThanEqual", "IgnoreCase", "NotIn", "Not", "In", "After",
                "Before", "LessThan", "GreaterThan", "IsNull", "IsNotNull", "True", "False"};

        /** Parses one condition part of a method name (e.g. "StatusNot" -> path status, op Not). */
        static Cond parse(String c) {
            for (String op : OPS) {
                if (c.endsWith(op) && c.length() > op.length()) {
                    return new Cond(toPath(c.substring(0, c.length() - op.length())), op);
                }
            }
            return new Cond(toPath(c), "Eq");
        }

        /** Converts "Applicant_UserId" style names into a property path "applicant.userId". */
        static String toPath(String s) {
            StringBuilder sb = new StringBuilder();
            for (String part : s.split("_")) {
                if (sb.length() > 0) sb.append('.');
                sb.append(Character.toLowerCase(part.charAt(0))).append(part.substring(1));
            }
            return sb.toString();
        }

        /** True if the operator needs a method argument (False / True / IsNull do not). */
        boolean needsArg() {
            return !(op.equals("True") || op.equals("False") || op.equals("IsNull") || op.equals("IsNotNull"));
        }

        /** Checks whether an entity value matches this condition. */
        @SuppressWarnings({"unchecked", "rawtypes"})
        boolean test(Object actual, Object arg) {
            return switch (op) {
                case "Eq" -> Objects.equals(actual, arg);
                case "Not" -> !Objects.equals(actual, arg);
                case "IgnoreCase" -> actual != null && arg != null && actual.toString().equalsIgnoreCase(arg.toString());
                case "In" -> ((Collection<?>) arg).contains(actual);
                case "NotIn" -> !((Collection<?>) arg).contains(actual);
                case "True" -> Boolean.TRUE.equals(actual);
                case "False" -> Boolean.FALSE.equals(actual);
                case "IsNull" -> actual == null;
                case "IsNotNull" -> actual != null;
                case "After", "GreaterThan" -> actual != null && ((Comparable) actual).compareTo(arg) > 0;
                case "Before", "LessThan" -> actual != null && ((Comparable) actual).compareTo(arg) < 0;
                case "LessThanEqual" -> actual != null && ((Comparable) actual).compareTo(arg) <= 0;
                case "GreaterThanEqual" -> actual != null && ((Comparable) actual).compareTo(arg) >= 0;
                default -> throw new IllegalStateException(op);
            };
        }
    }

    /** Sorts results according to the OrderBy part of the method name. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void sortBy(List<Object> list, List<String[]> orders) {
        Comparator<Object> cmp = null;
        for (String[] o : orders) {
            Comparator<Object> c = (a, b) -> {
                Comparable x = (Comparable) path(a, o[0]);
                Comparable y = (Comparable) path(b, o[0]);
                if (x == null && y == null) return 0;
                if (x == null) return 1;
                if (y == null) return -1;
                return x.compareTo(y);
            };
            if (o[1].equals("Desc")) c = c.reversed();
            cmp = cmp == null ? c : cmp.thenComparing(c);
        }
        if (cmp != null) list.sort(cmp);
    }

    // ------------------------------------------------------------------ store

    /** Stores an entity (runs @PrePersist and cascades). */
    private static Object save(Object entity) {
        Class<?> root = root(entity.getClass());
        Object id = idOf(entity);
        if (id == null) throw new IllegalStateException("Entity without id: " + entity.getClass().getSimpleName());
        prePersist(entity);
        STORE.computeIfAbsent(root, k -> new ConcurrentHashMap<>()).put(id, entity);
        cascade(entity, Collections.newSetFromMap(new IdentityHashMap<>()));
        return entity;
    }

    /** Deletes an entity. */
    private static void remove(Object entity) {
        Map<Object, Object> map = STORE.get(root(entity.getClass()));
        if (map != null) map.remove(idOf(entity));
    }

    /** Finds an entity by id. */
    private static Object byId(Class<?> domain, Object id) {
        Map<Object, Object> map = STORE.get(root(domain));
        Object o = map == null ? null : map.get(id);
        return domain.isInstance(o) ? o : null;
    }

    /** All stored entities of a type (including subclasses). */
    private static List<Object> all(Class<?> domain) {
        Map<Object, Object> map = STORE.get(root(domain));
        if (map == null) return new ArrayList<>();
        List<Object> list = new ArrayList<>();
        for (Object o : map.values()) if (domain.isInstance(o)) list.add(o);
        list.sort(Comparator.comparing(o -> String.valueOf(idOf(o))));
        return list;
    }

    /** Runs the cascade emulation for every stored entity. */
    static void cascadeAll() {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Map<Object, Object> map : new ArrayList<>(STORE.values())) {
            for (Object o : new ArrayList<>(map.values())) cascade(o, seen);
        }
    }

    /** Registers entities reachable through cascading relationships (JPA persist-on-flush). */
    private static void cascade(Object entity, Set<Object> seen) {
        if (!seen.add(entity)) return;
        for (Field f : fields(entity.getClass())) {
            CascadeType[] types = cascadeTypes(f);
            boolean persists = Arrays.stream(types).anyMatch(t -> t == CascadeType.ALL || t == CascadeType.PERSIST);
            if (!persists) continue;
            Object v = read(f, entity);
            if (v == null) continue;
            Collection<?> children = v instanceof Collection<?> c ? new ArrayList<>(c) : List.of(v);
            for (Object child : children) {
                if (child == null || idOf(child) == null) continue;
                prePersist(child);
                STORE.computeIfAbsent(root(child.getClass()), k -> new ConcurrentHashMap<>()).putIfAbsent(idOf(child), child);
                cascade(child, seen);
            }
        }
    }

    /** Reads the cascade settings of a relationship field. */
    private static CascadeType[] cascadeTypes(Field f) {
        if (f.isAnnotationPresent(OneToMany.class)) return f.getAnnotation(OneToMany.class).cascade();
        if (f.isAnnotationPresent(OneToOne.class)) return f.getAnnotation(OneToOne.class).cascade();
        if (f.isAnnotationPresent(ManyToOne.class)) return f.getAnnotation(ManyToOne.class).cascade();
        if (f.isAnnotationPresent(ManyToMany.class)) return f.getAnnotation(ManyToMany.class).cascade();
        return new CascadeType[0];
    }

    /** Calls @PrePersist methods (e.g. User.onCreate) like JPA does. */
    private static void prePersist(Object entity) {
        for (Class<?> c = entity.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.isAnnotationPresent(PrePersist.class)) {
                    try {
                        m.setAccessible(true);
                        m.invoke(entity);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
        }
    }

    /** The top @Entity class of a hierarchy (e.g. Applicant -> User). */
    private static Class<?> root(Class<?> c) {
        Class<?> root = c;
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            if (k.isAnnotationPresent(Entity.class)) root = k;
        }
        return root;
    }

    /** Reads the @Id field of an entity. */
    private static Object idOf(Object entity) {
        for (Field f : fields(entity.getClass())) {
            if (f.isAnnotationPresent(Id.class)) return read(f, entity);
        }
        return null;
    }

    private static final Map<Class<?>, List<Field>> FIELDS = new ConcurrentHashMap<>();

    /** All fields of a class including inherited ones. */
    private static List<Field> fields(Class<?> type) {
        return FIELDS.computeIfAbsent(type, t -> {
            List<Field> list = new ArrayList<>();
            for (Class<?> c = t; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    list.add(f);
                }
            }
            return list;
        });
    }

    /** Reads a field value via reflection. */
    private static Object read(Field f, Object o) {
        try {
            return f.get(o);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Reads a property by name. */
    static Object get(Object o, String prop) {
        if (o == null) return null;
        for (Field f : fields(o.getClass())) {
            if (f.getName().equals(prop)) return read(f, o);
        }
        throw new IllegalArgumentException("No property " + prop + " on " + o.getClass().getSimpleName());
    }

    /** Writes a property by name. */
    private static void set(Object o, String prop, Object value) {
        for (Field f : fields(o.getClass())) {
            if (f.getName().equals(prop)) {
                try {
                    f.set(o, value);
                    return;
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    /** Follows a dotted property path, e.g. "grantCall.callId". */
    private static Object path(Object o, String path) {
        Object cur = o;
        for (String p : path.split("\\.")) {
            cur = get(cur, p);
            if (cur == null) return null;
        }
        return cur;
    }
}
