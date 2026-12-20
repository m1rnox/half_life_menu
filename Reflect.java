package com.hlmenu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/** Small reflection helpers so the mod survives small vanilla API changes (26.1 is unobfuscated). */
final class Reflect {
	private Reflect() {}

	private static final Set<String> WARNED = new HashSet<>();

	private static void warn(String what, Throwable t) {
		if (WARNED.add(what)) HLMenuClient.LOGGER.warn("[hlmenu] reflection failed: {} ({})", what, t.toString());
	}

	/** Calls the first public/declared method named {@code name} whose arity and types match. */
	static Object call(Object target, String name, Object... args) {
		if (target == null) return null;
		Class<?> c = target.getClass();
		while (c != null) {
			for (Method m : c.getDeclaredMethods()) {
				if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
				if (!fits(m.getParameterTypes(), args)) continue;
				try {
					m.setAccessible(true);
					return m.invoke(target, args);
				} catch (Throwable t) {
					warn(c.getSimpleName() + "#" + name, t);
					return null;
				}
			}
			c = c.getSuperclass();
		}
		warn(target.getClass().getSimpleName() + "#" + name + " not found", new NoSuchMethodException(name));
		return null;
	}

	static Object field(Object target, String name) {
		Class<?> c = target == null ? null : target.getClass();
		while (c != null) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f.get(target);
			} catch (NoSuchFieldException e) {
				c = c.getSuperclass();
			} catch (Throwable t) {
				warn("field " + name, t);
				return null;
			}
		}
		return null;
	}

	/** Creates an instance of {@code className} using the constructor that best matches the given args (prefix matching). */
	static Object construct(String className, Object... preferredArgs) {
		try {
			Class<?> cls = Class.forName(className);
			Constructor<?> best = null;
			for (Constructor<?> k : cls.getConstructors()) {
				int n = k.getParameterCount();
				if (n > preferredArgs.length) continue;
				Object[] a = java.util.Arrays.copyOf(preferredArgs, n);
				if (fits(k.getParameterTypes(), a) && (best == null || n > best.getParameterCount())) best = k;
			}
			if (best == null) {
				warn("no constructor for " + className, new NoSuchMethodException(className));
				return null;
			}
			return best.newInstance(java.util.Arrays.copyOf(preferredArgs, best.getParameterCount()));
		} catch (Throwable t) {
			warn("construct " + className, t);
			return null;
		}
	}

	private static boolean fits(Class<?>[] types, Object[] args) {
		for (int i = 0; i < types.length; i++) {
			Class<?> t = box(types[i]);
			if (args[i] != null && !t.isInstance(args[i])) return false;
			if (args[i] == null && types[i].isPrimitive()) return false;
		}
		return true;
	}

	private static Class<?> box(Class<?> c) {
		if (!c.isPrimitive()) return c;
		if (c == boolean.class) return Boolean.class;
		if (c == int.class) return Integer.class;
		if (c == float.class) return Float.class;
		if (c == double.class) return Double.class;
		if (c == long.class) return Long.class;
		return c;
	}
}
