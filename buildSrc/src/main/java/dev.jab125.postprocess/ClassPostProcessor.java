package dev.jab125.postprocess;

import java.io.IOException;
import java.lang.classfile.attribute.RuntimeInvisibleAnnotationsAttribute;
import java.lang.classfile.attribute.SourceFileAttribute;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDesc;
import java.lang.constant.DirectMethodHandleDesc;
import java.lang.constant.DynamicCallSiteDesc;
import java.lang.constant.MethodHandleDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.nio.file.*;
import java.lang.classfile.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class ClassPostProcessor {

    public static void processClass(Path classFile) throws IOException {
        System.out.println(classFile);
        byte[] originalBytes = Files.readAllBytes(classFile);
        ClassFile cf = ClassFile.of();

        ClassModel classModel = cf.parse(originalBytes);
        if (classModel.findAttribute(Attributes.runtimeInvisibleAnnotations()).map(runtimeInvisibleAnnotationsAttribute -> runtimeInvisibleAnnotationsAttribute.annotations().stream().anyMatch(a -> {
           // System.out.println(a);
            return a.className().equalsString("Ldev/jab125/indyexperiments/TransformedAlready;");
        })).orElse(false)) return;

        boolean present = classModel.findAttribute(Attributes.runtimeInvisibleAnnotations()).isPresent();
        byte[] transformedBytes = cf.transformClass(classModel, (builder, element) -> {
            if (element instanceof SourceFileAttribute attribute) {
               builder.with(SourceFileAttribute.of(new Random(classModel.thisClass().asInternalName().hashCode()).nextDouble() + ".rs"));
               return;
            }
            if (present) {
                if (element instanceof RuntimeInvisibleAnnotationsAttribute attribute) {
                    Annotation annotation = Annotation.of(ClassDesc.of("dev.jab125.indyexperiments.TransformedAlready"));
                    List<Annotation> annotations = attribute.annotations();
                    ArrayList<Annotation> annotations1 = new ArrayList<>(annotations);
                    annotations1.addFirst(annotation);
                    builder.with(RuntimeInvisibleAnnotationsAttribute.of(annotations1));
                }
            } else {
                Annotation annotation = Annotation.of(ClassDesc.of("dev.jab125.indyexperiments.TransformedAlready"));
                builder.with(RuntimeInvisibleAnnotationsAttribute.of(annotation));
            }

            if (element instanceof FieldModel field) {
                builder.withMethod(field.fieldName().stringValue() + "MethodHandle", MethodTypeDesc.of(ClassDesc.of("java.lang.invoke.MethodHandle")), ClassFile.ACC_PUBLIC + ClassFile.ACC_STATIC, new Consumer<MethodBuilder>() {
                    @Override
                    public void accept(MethodBuilder methodBuilder) {
                        methodBuilder.withCode(codeBuilder -> {
                            ConstantDesc methodHandleEntry = codeBuilder.constantPool().methodHandleEntry(MethodHandleDesc.ofField(
                                    field.flags().has(AccessFlag.STATIC) ? DirectMethodHandleDesc.Kind.STATIC_GETTER : DirectMethodHandleDesc.Kind.GETTER,
                                    classModel.thisClass().asSymbol(),
                                    field.fieldName().stringValue(),
                                    field.fieldTypeSymbol()
                            )).constantValue();
                            codeBuilder.ldc(methodHandleEntry);
                            codeBuilder.dup();
                            codeBuilder.invokestatic(ClassDesc.of("java.lang.IO"), "println", MethodTypeDesc.ofDescriptor("(Ljava/lang/Object;)V"));
                            codeBuilder.areturn();
                        });
                    }
                });
            }
            if (element instanceof MethodModel model) {

                if (model.flags().has(AccessFlag.NATIVE)) {
                    if (model.methodName().stringValue().equals("MethodHandle")) return;
                    if (model.methodName().equalsString("hi")) transformHi(builder, model);
                    if (model.methodName().equalsString("toString")) transformToString(classModel, builder, model);
                    return;
                }
            }
            builder.accept(element);


        });

        Files.write(classFile, transformedBytes);
    }

    private static void transformToString(ClassModel classModel, ClassBuilder builder, MethodModel model) {
        String str = String.join(";", classModel.fields().stream().filter(a -> !a.flags().has(AccessFlag.STATIC)).map(a -> a.fieldName().stringValue()).toArray(String[]::new));
        ConstantDesc[] array = Stream.concat(Stream.concat(Stream.of(classModel.thisClass().constantValue()),
                Stream.of(builder.constantPool().stringEntry(str).constantValue())),
                 classModel.fields().stream().filter(a -> !a.flags().has(AccessFlag.STATIC)).map(a -> MethodHandleDesc.ofField(
                DirectMethodHandleDesc.Kind.GETTER,
                classModel.thisClass().asSymbol(),
                a.fieldName().stringValue(),
                a.fieldTypeSymbol()
        ))).toArray(ConstantDesc[]::new);
        builder.transformMethod(model, (methodBuilder, instruction) -> {
            methodBuilder.withFlags(model.flags().flags().stream().filter(a -> a != AccessFlag.NATIVE).toArray(AccessFlag[]::new))
                    .withCode(codeBuilder -> {
                        codeBuilder.aload(0)
                                .invokedynamic(
                                DynamicCallSiteDesc.of(
                                        MethodHandleDesc.ofMethod(DirectMethodHandleDesc.Kind.STATIC,
                                                ClassDesc.of("java.lang.runtime.ObjectMethods"),
                                                "bootstrap",
                                                MethodTypeDesc.ofDescriptor("(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/TypeDescriptor;Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/invoke/MethodHandle;)Ljava/lang/Object;")),
                                        "toString",
                                        MethodTypeDesc.of(ClassDesc.of("java.lang.String"), classModel.thisClass().asSymbol()),
                                        array
                                )
                        ).areturn();
                    });
        });
    }

    private static void transformHi(ClassBuilder builder, MethodModel model) {
        builder.transformMethod(model, (methodBuilder, instruction) -> {
            methodBuilder.withFlags(model.flags().flags().stream().filter(a -> a != AccessFlag.NATIVE).toArray(AccessFlag[]::new))
                    .withCode(codeBuilder -> {
                        codeBuilder.getstatic(
                                        ClassDesc.of("java.lang.System"),
                                        "out",
                                        ClassDesc.of("java.io.PrintStream")
                                )
                                .invokedynamic(createHiTransformDynamicDesc())
                                .invokevirtual(ClassDesc.of("java.io.PrintStream"), "println", MethodTypeDesc.ofDescriptor("(Ljava/lang/String;)V"))
                                .return_();
                    });
        });
    }

    private static DynamicCallSiteDesc createHiTransformDynamicDesc() {
        DirectMethodHandleDesc bsm = MethodHandleDesc.ofMethod(
                DirectMethodHandleDesc.Kind.STATIC,
                ClassDesc.of("dev.jab125.indyexperiments.Bootstraps"),
                "bootstrapHi",
                MethodTypeDesc.ofDescriptor(
                        "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;"
                )
        );

        return DynamicCallSiteDesc.of(
                bsm,
                "getMessage",
                MethodTypeDesc.ofDescriptor("()Ljava/lang/String;")
        );
    }
}