OpenStack Swift Client
=====

[![Build](https://github.com/iterate-ch/java-openstack-swift/actions/workflows/build.yml/badge.svg)](https://github.com/iterate-ch/java-openstack-swift/actions/workflows/build.yml)

Java client for OpenStack Swift object storage. Fork of the Rackspace Cloudfiles project, heavily refactored with support for Keystone (v2.0 and v3) and legacy (v1.0 and v1.1) authentication.

Requires Java 8 or later.

Maven Dependency
-----

```xml
<dependency>
  <groupId>ch.iterate.openstack</groupId>
  <artifactId>swift</artifactId>
  <version>2.5.15</version>
</dependency>
```

Versions up to 2.5.12 are available from Maven Central. For later releases, add this repository:

```xml
<repositories>
  <repository>
    <id>maven.cyberduck.io-release</id>
    <url>https://s3-eu-west-1.amazonaws.com/repo.maven.cyberduck.io/releases/</url>
    <releases><enabled>true</enabled></releases>
    <snapshots><enabled>false</enabled></snapshots>
  </repository>
</repositories>
```

Snapshots
-----

Every push to `master` is deployed to the snapshot repository:

```xml
<repositories>
  <repository>
    <id>maven.cyberduck.io-snapshot</id>
    <url>https://s3-eu-west-1.amazonaws.com/repo.maven.cyberduck.io/snapshots/</url>
    <releases><enabled>false</enabled></releases>
    <snapshots><enabled>true</enabled></snapshots>
  </repository>
</repositories>
```

Usage
-----

```java
import ch.iterate.openstack.swift.Client;
import ch.iterate.openstack.swift.model.Region;
import ch.iterate.openstack.swift.model.StorageObject;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public class Example {
    public static void main(String[] args) throws Exception {
        // Socket timeout in milliseconds
        Client client = new Client(60000);
        try {
            client.authenticate(Client.AuthVersion.v3,
                    URI.create("https://keystone.example.com/v3/auth/tokens"),
                    "username", "password", "project");

            // Use the first region returned by the identity service
            Region region = client.getRegions().iterator().next();

            client.createContainer(region, "container");
            client.storeObject(region, "container",
                    new ByteArrayInputStream("Hello".getBytes(StandardCharsets.UTF_8)),
                    "text/plain", "hello.txt", Collections.<String, String>emptyMap());

            for(StorageObject object : client.listObjects(region, "container")) {
                System.out.println(object.getName() + " " + object.getSize());
            }
            System.out.println(client.getObject(region, "container", "hello.txt").getResponseBodyAsString());

            client.deleteObject(region, "container", "hello.txt");
            client.deleteContainer(region, "container");
        }
        finally {
            client.disconnect();
        }
    }
}
```

`Client.AuthVersion.v3` uses the Keystone domain named `default`. For another domain, pass a request to `client.authenticate(...)` instead:

```java
new Authentication3UsernamePasswordProjectRequest(uri, "username", "password", "project", "domain")
```

Other authentication requests, such as access key and secret key, are in the package `ch.iterate.openstack.swift.method`.

Building
-----

```bash
mvn verify
```

License
-----

Released under the [MIT license](LICENSE) unless otherwise noted.
