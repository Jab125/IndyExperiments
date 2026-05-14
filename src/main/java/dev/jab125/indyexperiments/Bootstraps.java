package dev.jab125.indyexperiments;

import java.lang.invoke.CallSite;
import java.lang.invoke.ConstantCallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.ArrayList;

public class Bootstraps {
	public static CallSite bootstrapHi(MethodHandles.Lookup lookup, String name, MethodType type) {
		return new ConstantCallSite(MethodHandles.constant(String.class, "hi"));
	}
}
