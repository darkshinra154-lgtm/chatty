FROM node:22-alpine
WORKDIR /app
COPY package.json ./
RUN npm install --omit=dev
COPY src ./src
COPY migrations ./migrations
COPY seeds ./seeds
RUN mkdir -p /app/uploads
EXPOSE 3000
CMD ["node", "src/server.js"]
