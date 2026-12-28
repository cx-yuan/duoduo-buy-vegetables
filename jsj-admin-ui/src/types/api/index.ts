/**
 * API 类型统一导出
 */
export * from "./common";

// 登录模块
export * from "./login";
export * from "./menu";

// System 模块
export * from "./system/user";
export * from "./system/role";
export * from "./system/menu";
export * from "./system/dept";
export * from "./system/post";
export * from "./system/dict";
export * from "./system/config";
export * from "./system/notice";

// dd 业务模块
export * from "./dd/category";
export * from "./dd/product";
export * from "./dd/stock";
export * from "./dd/consumer";
export * from "./dd/leader";
export * from "./dd/leaderApplication";
export * from "./dd/banner";
export * from "./dd/pickup";
export * from "./dd/order";
export * from "./dd/delivery";
export * from "./dd/verify";
export * from "./dd/feedback";
export * from "./dd/refund";
export * from "./dd/review";
export * from "./dd/dashboard";

// monitor 模块
export * from "./monitor/cache";
export * from "./monitor/job";
export * from "./monitor/jobLog";
export * from "./monitor/logininfor";
export * from "./monitor/operlog";
export * from "./monitor/online";

// 代码生成模块
export * from "./tool/gen";
