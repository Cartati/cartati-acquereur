FROM nginx:alpine
COPY nginx.conf /etc/nginx/nginx.conf
COPY dist/acquereur/browser/ /usr/share/nginx/html/
USER nginx
EXPOSE 4200
HEALTHCHECK --interval=20s --timeout=5s CMD wget -qO- http://127.0.0.1:4200/health || exit 1
ENTRYPOINT ["nginx","-g","daemon off;"]
