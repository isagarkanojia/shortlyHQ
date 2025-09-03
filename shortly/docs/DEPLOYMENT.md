# Deployment Guide

## Production Deployment

### Prerequisites
- Docker and Docker Compose
- Domain name (optional)
- SSL certificate (for HTTPS)
- Monitoring system (optional)

### Environment Variables

| Variable | Description | Default | Required |
|----------|-------------|---------|----------|
| `SHORTIE_BASE_URL` | Base URL for shortened links | `http://localhost:2000` | Yes |
| `SPRING_CASSANDRA_CONTACT_POINTS` | Cassandra contact points | `localhost:9042` | Yes |
| `SPRING_CASSANDRA_KEYSPACE_NAME` | Cassandra keyspace name | `urlshortener` | No |
| `SPRING_CASSANDRA_LOCAL_DATACENTER` | Cassandra datacenter | `datacenter1` | No |
| `SPRING_CASSANDRA_PORT` | Cassandra port | `9042` | No |

### Docker Compose Production Setup

Create a `docker-compose.prod.yml`:

```yaml
version: '3.8'

services:
  cassandra:
    image: cassandra:5.0
    container_name: cassandra-prod
    ports:
      - "9042:9042"
    environment:
      - CASSANDRA_CLUSTER_NAME=urlshortener-prod
      - CASSANDRA_DC=datacenter1
      - CASSANDRA_RACK=rack1
    volumes:
      - cassandra_data:/var/lib/cassandra
    networks:
      - app-network
    restart: unless-stopped
    healthcheck:
      test: ["CMD-SHELL", "cqlsh -e 'describe keyspaces' || exit 1"]
      interval: 30s
      timeout: 10s
      retries: 5

  shortie-app:
    build: .
    container_name: shortie-app-prod
    ports:
      - "2000:2000"
    depends_on:
      cassandra:
        condition: service_healthy
    environment:
      - SPRING_CASSANDRA_CONTACT_POINTS=cassandra:9042
      - SPRING_CASSANDRA_KEYSPACE_NAME=urlshortener
      - SPRING_CASSANDRA_LOCAL_DATACENTER=datacenter1
      - SPRING_CASSANDRA_PORT=9042
      - SHORTIE_BASE_URL=${SHORTIE_BASE_URL}
    networks:
      - app-network
    restart: unless-stopped
    healthcheck:
      test: ["CMD-SHELL", "curl -f http://localhost:2000/health || exit 1"]
      interval: 30s
      timeout: 10s
      retries: 3

volumes:
  cassandra_data:

networks:
  app-network:
    driver: bridge
```

### Deployment Steps

1. **Set Environment Variables**:
```bash
export SHORTIE_BASE_URL=https://your-domain.com
```

2. **Deploy with Production Compose**:
```bash
docker-compose -f docker-compose.prod.yml build --no-cache
docker-compose -f docker-compose.prod.yml up -d
```

3. **Setup Database Schema**:
```bash
./scripts/start.sh
```

4. **Verify Deployment**:
```bash
./scripts/health-check.sh
./scripts/test.sh
```

---

## Cloud Deployment Options

### Railway (Recommended)

1. **Connect GitHub Repository**:
   - Go to [Railway](https://railway.app)
   - Connect your GitHub repository

2. **Set Environment Variables**:
   ```
   SHORTIE_BASE_URL=https://your-app.railway.app
   SPRING_CASSANDRA_CONTACT_POINTS=your-cassandra-host:9042
   SPRING_CASSANDRA_KEYSPACE_NAME=urlshortener
   SPRING_CASSANDRA_LOCAL_DATACENTER=datacenter1
   ```

3. **Deploy**:
   - Railway will automatically build and deploy
   - Monitor deployment in Railway dashboard

### Heroku

1. **Create Procfile**:
```bash
echo "web: java -jar target/shortie-0.0.1-SNAPSHOT.jar" > Procfile
```

2. **Deploy**:
```bash
git push heroku main
```

3. **Set Environment Variables**:
```bash
heroku config:set SHORTIE_BASE_URL=https://your-app.herokuapp.com
```

### DigitalOcean App Platform

1. **Create App**:
   - Go to DigitalOcean App Platform
   - Connect GitHub repository

2. **Configure Environment**:
   - Set environment variables in dashboard
   - Configure build settings

3. **Deploy**:
   - App Platform will automatically deploy

---

## Kubernetes Deployment

### Namespace
```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: urlshortener
```

### ConfigMap
```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: urlshortener-config
  namespace: urlshortener
data:
  SHORTIE_BASE_URL: "https://your-domain.com"
  SPRING_CASSANDRA_KEYSPACE_NAME: "urlshortener"
  SPRING_CASSANDRA_LOCAL_DATACENTER: "datacenter1"
```

### Deployment
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: urlshortener-app
  namespace: urlshortener
spec:
  replicas: 3
  selector:
    matchLabels:
      app: urlshortener-app
  template:
    metadata:
      labels:
        app: urlshortener-app
    spec:
      containers:
      - name: urlshortener
        image: your-registry/urlshortener:latest
        ports:
        - containerPort: 2000
        envFrom:
        - configMapRef:
            name: urlshortener-config
        livenessProbe:
          httpGet:
            path: /health
            port: 2000
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /health/db
            port: 2000
          initialDelaySeconds: 5
          periodSeconds: 5
```

### Service
```yaml
apiVersion: v1
kind: Service
metadata:
  name: urlshortener-service
  namespace: urlshortener
spec:
  selector:
    app: urlshortener-app
  ports:
  - port: 80
    targetPort: 2000
  type: LoadBalancer
```

---

## Monitoring and Alerting

### Health Check Monitoring

1. **Setup Monitoring Script**:
```bash
# Add to crontab for regular health checks
*/5 * * * * /path/to/scripts/health-check.sh simple
```

2. **Integration with Monitoring Systems**:

**Prometheus**:
```yaml
- job_name: 'urlshortener'
  static_configs:
  - targets: ['localhost:2000']
  metrics_path: /health/db
  scrape_interval: 30s
```

**Grafana Dashboard**:
- Create dashboard with health endpoint metrics
- Set up alerts for health check failures

**Nagios/Icinga**:
```bash
# Add to monitoring configuration
define service {
    use                 generic-service
    host_name           urlshortener-server
    service_description URL Shortener Health
    check_command       check_http!-H localhost -p 2000 -u /health -s "UP"
}
```

### Log Monitoring

1. **Application Logs**:
```bash
# Monitor application logs
docker-compose logs -f shortie-app | grep ERROR
```

2. **Database Logs**:
```bash
# Monitor database logs
docker-compose logs -f cassandra | grep ERROR
```

---

## Security Considerations

### Production Security Checklist

- [ ] **HTTPS/TLS**: Use SSL certificates for HTTPS
- [ ] **Firewall**: Configure firewall rules
- [ ] **Authentication**: Add API authentication
- [ ] **Rate Limiting**: Implement rate limiting
- [ ] **Input Validation**: Validate all inputs
- [ ] **Database Security**: Secure database access
- [ ] **Container Security**: Use non-root containers
- [ ] **Secrets Management**: Use proper secrets management

### SSL/TLS Setup

1. **Obtain SSL Certificate**:
```bash
# Using Let's Encrypt
certbot certonly --standalone -d your-domain.com
```

2. **Configure Nginx Reverse Proxy**:
```nginx
server {
    listen 443 ssl;
    server_name your-domain.com;
    
    ssl_certificate /path/to/certificate.crt;
    ssl_certificate_key /path/to/private.key;
    
    location / {
        proxy_pass http://localhost:2000;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## Backup and Recovery

### Database Backup

1. **Automated Backup Script**:
```bash
#!/bin/bash
# backup-cassandra.sh
docker exec cassandra nodetool snapshot urlshortener
docker cp cassandra:/var/lib/cassandra/data/urlshortener/urls-*/snapshots/$(date +%Y%m%d) ./backup/
```

2. **Schedule Backups**:
```bash
# Add to crontab
0 2 * * * /path/to/backup-cassandra.sh
```

### Recovery

1. **Restore from Backup**:
```bash
# Stop application
docker-compose down

# Restore data
docker cp ./backup/ cassandra:/var/lib/cassandra/data/urlshortener/urls-*/

# Start application
docker-compose up -d
```

---

## Performance Optimization

### Production Optimizations

1. **JVM Tuning**:
```bash
# Add to Dockerfile
ENV JAVA_OPTS="-Xms512m -Xmx2g -XX:+UseG1GC"
```

2. **Database Optimization**:
```sql
-- Create indexes for better performance
CREATE INDEX ON urls (created_at);
```

3. **Connection Pooling**:
```yaml
# application.yml
spring:
  cassandra:
    pool:
      max-connections-per-host: 8
      max-requests-per-connection: 1024
```

---

## Troubleshooting

### Common Issues

1. **Application Won't Start**:
```bash
# Check logs
docker-compose logs shortie-app

# Check health
./scripts/health-check.sh
```

2. **Database Connection Issues**:
```bash
# Check Cassandra status
docker exec cassandra nodetool status

# Check database health
curl http://localhost:2000/health/db
```

3. **Performance Issues**:
```bash
# Check system resources
./scripts/health-check.sh resources

# Monitor database performance
docker exec cassandra nodetool tpstats
```

### Support

For issues and questions:
1. Check the logs: `docker-compose logs -f`
2. Run health checks: `./scripts/health-check.sh`
3. Review this documentation
4. Check GitHub issues
