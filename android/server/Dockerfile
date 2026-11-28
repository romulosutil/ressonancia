# Build :server:installDist before building this image from android/server/.
FROM eclipse-temurin:21-jre
WORKDIR /opt/ressonancia
COPY build/install/server/ ./
RUN mkdir /data && chown -R 10001:10001 /data /opt/ressonancia
USER 10001:10001
ENV HOST=0.0.0.0 PORT=8080 ROOM_DATA_DIR=/data
EXPOSE 8080
VOLUME ["/data"]
ENTRYPOINT ["bin/server"]
