package com.andycknight.joblog.jobapplication;

import org.jsoup.Connection;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.*;
import java.util.Set;

@Service
public final class JobAdvertUrlFetcher {
    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");
    private static final Set<Integer> ALLOWED_PORTS = Set.of(80, 443);
    private static final int MAX_REDIRECTS = 5;

    public Document fetch(String userUrl) throws IOException {
        URI uri = validate(userUrl);

        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            Connection.Response res = Jsoup.connect(uri.toString())
                    .followRedirects(false)          // handle redirects ourselves
                    .timeout(5_000)
                    .maxBodySize(2 * 1024 * 1024)    // 2 MB
                    .ignoreHttpErrors(true)
                    .userAgent("Mozilla/5.0 (X11; Ubuntu; Linux x86_64; rv:159.0) Gecko/20100101 Firefox/159.0")
                    .execute();

            int status = res.statusCode();
            if (status >= 300 && status < 400) {
                String location = res.header("Location");
                if (location == null) throw new IOException("Fetch failed");
                uri = validate(uri.resolve(location).toString()); // re-check every hop
                continue;
            }
            if (status != 200) {
                throw new HttpStatusException("Fetch failed", status, uri.toString());
            }
            return res.parse();
        }
        throw new IOException("Fetch failed");
    }

    private URI validate(String raw) throws IOException {
        URI uri;
        try {
            uri = new URI(raw).normalize();
        } catch (URISyntaxException e) {
            throw new IOException("Invalid URL");
        }

        String scheme = uri.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase()))
            throw new IOException("URL not allowed");
        if (uri.getRawUserInfo() != null)
            throw new IOException("URL not allowed");

        String host = uri.getHost();
        if (host == null) throw new IOException("URL not allowed");

        int port = uri.getPort() != -1
                ? uri.getPort()
                : scheme.equalsIgnoreCase("https") ? 443 : 80;
        if (!ALLOWED_PORTS.contains(port))
            throw new IOException("URL not allowed");

        for (InetAddress addr : InetAddress.getAllByName(host)) {
            if (isForbidden(addr)) throw new IOException("URL not allowed");
        }
        return uri;
    }

    private boolean isForbidden(InetAddress address) {
        return address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()
                || isIpv6UniqueLocal(address)
                || isIpv4SharedAddressSpace(address);
    }

    private boolean isIpv6UniqueLocal(InetAddress address) {
        // IPv6 Unique Local prefix: fc00::/7
        return address instanceof Inet6Address
                && (address.getAddress()[0] & 0xFE) == 0xFC;
    }

    private boolean isIpv4SharedAddressSpace(InetAddress address) {
        // IPv4 shared address space: 100.64.0.0/10
        byte[] b = address.getAddress();
        return address instanceof Inet4Address
                && (b[0] & 0xFF) == 100
                && (b[1] & 0xC0) == 64;
    }
}