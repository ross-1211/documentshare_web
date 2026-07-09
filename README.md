# 文档共享网站

本项目按 `设计要求.txt` 实现，采用 Spring Boot 后端和本地 Vue 前端。

## 功能覆盖

- 管理员：用户权限查看、公告查看、文档类别管理、文档质量状态、下载统计、举报记录。
- 用户：分类查询、关键词查询、推荐文档、文档预览、上传、下载、评价、举报。
- 管理员也可使用全部用户功能。

## 启动方式

后端：

```bash
cd D:\Web\documentshare_web\backend
mvn spring-boot:run
```

前端：

```bash
cd D:\Web\documentshare_web\frontend
npm install
npm run dev
```

访问：

```text
http://localhost:5173
```

前端通过 Vite 代理访问 `http://localhost:8080/api`。
