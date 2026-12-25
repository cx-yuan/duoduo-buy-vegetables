package com.szmirren.common;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * JSJ 脚手架 jsj-service 模块默认包名与相对路径。
 * <p>
 * Entity / Mapper / Service / DTO → {@link #REL_SERVICE_JAVA}<br>
 * Controller / Req / Resp → {@link #REL_MINI_JAVA}
 */
public final class JsjCommonConstants {

	private JsjCommonConstants() {
	}

	/** jsj-service 业务根包 */
	public static final String SERVICE_ROOT = "com.ddmc.service";

	public static final String PKG_ENTITY = SERVICE_ROOT + ".model";
	public static final String PKG_MAPPER = SERVICE_ROOT + ".mapper";
	public static final String PKG_SERVICE = SERVICE_ROOT + ".service";
	public static final String PKG_SERVICE_IMPL = SERVICE_ROOT + ".service.impl";
	public static final String PKG_DTO = SERVICE_ROOT + ".dto";

	/** jsj-mini API 层默认包 */
	public static final String PKG_MINI_CONTROLLER = "com.ddmc.controller";
	public static final String PKG_MINI_REQUEST = "com.ddmc.request";
	public static final String PKG_MINI_RESPONSE = "com.ddmc.response";

	/** 相对路径：从 generator 模块运行时指向 jsj-service Java 源码根 */
	public static final String REL_SERVICE_JAVA = "../jsj-service/src/main/java";

	/** 相对路径：jsj-mini Java 源码根（Controller / Req / Resp） */
	public static final String REL_MINI_JAVA = "../jsj-mini/src/main/java";

	/** 相对路径：jsj-service 资源目录（Mapper XML） */
	public static final String REL_SERVICE_RESOURCES = "../jsj-service/src/main/resources";

	/** @deprecated 兼容旧引用，等同 {@link #REL_SERVICE_JAVA} */
	@Deprecated
	public static final String REL_COMMON_JAVA = REL_SERVICE_JAVA;

	/** @deprecated 兼容旧引用，等同 {@link #REL_SERVICE_RESOURCES} */
	@Deprecated
	public static final String REL_COMMON_RESOURCES = REL_SERVICE_RESOURCES;

	/**
	 * 归一化为 jsj-service Java 源码根。
	 * <p>
	 * 界面若误选 jsj-mini / jsj-common，也会自动改写到 jsj-service，避免 Entity/Mapper/Service 落到错误模块。
	 */
	public static String resolveServiceJavaPath(String projectPath) {
		if (projectPath == null || projectPath.isBlank()) {
			return REL_SERVICE_JAVA;
		}
		String normalized = projectPath.replace('\\', '/').trim();
		if (normalized.contains("jsj-mini")) {
			return normalized.replace("jsj-mini", "jsj-service");
		}
		if (normalized.contains("jsj-common")) {
			return normalized.replace("jsj-common", "jsj-service");
		}
		if (normalized.contains("jsj-service")) {
			return normalized;
		}
		return REL_SERVICE_JAVA;
	}

	/**
	 * 由存放目录推导 jsj-mini Java 目录（Controller / Req / Resp）。
	 */
	public static String resolveApiJavaPath(String projectPath) {
		if (projectPath == null || projectPath.isBlank()) {
			return REL_MINI_JAVA;
		}
		String normalized = projectPath.replace('\\', '/').trim();
		if (normalized.contains("jsj-service")) {
			return normalized.replace("jsj-service", "jsj-mini");
		}
		if (normalized.contains("jsj-common")) {
			return normalized.replace("jsj-common", "jsj-mini");
		}
		if (normalized.contains("jsj-mini")) {
			return normalized;
		}
		return REL_MINI_JAVA;
	}

	/**
	 * 由存放目录推导 jsj-service resources 目录（Mapper XML）。
	 */
	public static String resolveServiceResourcesPath(String projectPath) {
		String serviceJava = resolveServiceJavaPath(projectPath);
		String normalized = serviceJava.replace('\\', '/');
		if (normalized.endsWith("/src/main/java")) {
			return normalized.substring(0, normalized.length() - "/java".length()) + "/resources";
		}
		return REL_SERVICE_RESOURCES;
	}

	/** @deprecated 使用 {@link #resolveServiceResourcesPath(String)} */
	@Deprecated
	public static String resolveCommonResourcesPath(String serviceJavaPath) {
		return resolveServiceResourcesPath(serviceJavaPath);
	}

	/**
	 * 将界面输入的项目路径解析为实际输出目录（相对路径基于 user.dir）。
	 */
	public static Path resolveOutputBase(String projectPath) {
		Path base = Paths.get(projectPath.trim());
		if (!base.isAbsolute()) {
			base = Paths.get(System.getProperty("user.dir")).resolve(base).normalize();
		} else {
			base = base.normalize();
		}
		return base;
	}
}
