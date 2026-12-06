# Container deployment

The Jenkins build creates a WAR, then `docker/Dockerfile` packages it into Tomcat 10.1 / Java 21. The image expects runtime environment variables for Oracle and JWT configuration. Oracle should be a managed/private database service or a separately operated database VM; do not publish port 1521 to the internet.

On the Azure VM, install Docker Engine and copy `ops/deploy-employee-management-container.sh` to `/usr/local/sbin/` as a root-owned executable. Create `/etc/employee-management/{dev,qa,prod}.env` with mode 0600 and the correct environment's DB/JWT settings. The VM must have read-only access to the image registry (`docker login` with a dedicated token). The app binds to loopback ports by default; expose it through Nginx or Azure Application Gateway with TLS.
