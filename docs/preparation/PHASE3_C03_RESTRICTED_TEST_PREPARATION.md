# Phase 3G C03 restricted testing preparation

**Owner scheduling and takeover:** iPhone testing requested after Quant/AI; scheduling deferral only, original 110 and Phase 4 entry gate remain unchanged pending explicit revised gate. Use [Android takeover checklist](PHASE3_C03_ANDROID_TAKEOVER.md) for Codex-first implementation and owner/GPT manual work. No activation.

## Android-only package 2 execution boundary — 14 December 2026

**14 December 2026 — O02 scoped owner authorization received; no activation.** In response to the three final questions the owner confirms sole laptop hotspot client and authorizes temporary restricted Android-only HTTPS testing, including narrowly scoped firewall rule and temporary certificate trust subject to verified prerequisites. Retain the established INR 0 ceiling: no paid purchase or external provider is authorized by the general approval. Windows elevation and installation of the verified public test CA are personally controlled by the owner. No iPhone available. No DNS/ICS changes, no public ingress, no C02 mutations, no credential sharing or security bypass. The authorization is for a bounded lab, not a waiver of the remaining C02 trace-evidence gate or other original criteria. Before activation establish the applicable C02 prerequisite from existing records, verify the actual Android peer address and reverse reachability using a non-sensitive gated probe, and validate the exact C03 topology, preserved stopped containers/volumes, independent credentials and certificate material. If a prerequisite fails, stop; do not open a wider rule. Package 2 reserved for qualified local implementation. O02 approval component satisfied for Android only; physical-device execution pending.

Exact-source inspection at a24881e: application.properties maps PUBLIC_URL and CORS_ORIGINS directly; SecurityConfig permits exact configured origins, credentialed requests and Secure CSRF cookies when configured. Dockerfile.web uses same-origin /api. PasskeyService derives RP ID from PUBLIC_URL host and exact allowed origin; DevelopmentOrigin only canonicalizes HTTP loopback literals and leaves HTTPS unchanged. This does not prove startup or WebAuthn acceptance using a private IP. Caddy documents locally issued IP-address TLS certificates (https://caddyserver.com/docs/automatic-https); WebAuthn requires a valid domain RP ID (https://www.w3.org/TR/webauthn-3/). No source changes proposed to relax those checks.

Local executor order:
1. Recover existing C02 exact interception evidence if available, without replay. Respect the canonical C02 prerequisite; if strict closure cannot be established, continue only offline C03 preparation and report the boundary.
2. Inventory C03 preserved containers, volumes, candidate source, image identities and private local configuration without disclosing secrets. Do not recreate or delete existing volumes or change C02. Resolve private-IP versus stable local hostname feasibility; preserve Windows ICS on UDP 53 and all firewall profiles. Do not use a public tunnel, public DNS, paid hosting or third-party control plane. 
3. Before app ingress, validate precise host/Android-peer identity on the owner's hotspot, local IP certificate SAN and trust plan, exact binding, origin, route and reversible single-peer firewall controls. If an approved temporary probe is required, serve only an inert response on the approved port to the exact verified peer, with cleanup on failure. Do not expose app, database or mail until gates pass. No certificate warning bypass.
4. If the IP-only route is feasible, use a separate local HTTPS origin, same-origin /api, matching PUBLIC_URL/CORS_ORIGINS, Secure cookies, dedicated CA storage, app and DB network isolation, loopback-only operator Mailpit, and the original 26 off flags. Validate offline before starting. If the app cannot start securely with an IP host, stop and preserve; do not weaken RP or origin validation. Limit scope to supported password/MFA and UI checks; passkeys remain blocked until proper hostname support. 
5. Verify exact HTTPS trust, allowed-peer access and denied-peer boundary using available evidence; distinguish unavailable independent denied-peer test from a pass. Verify protected route and CSRF behavior with controlled synthetic identities, mail capture, Android browser/touch/rotation/zoom/back/offline and TalkBack. No financial writes, no trusted-data or all-product claim. iPhone/VoiceOver unavailable. Owner operates all factors and CA trust privately.
6. Stop restricted ingress at end or failure, remove only lab-specific firewall/trust entries and preserve all data/volumes. Publish sanitized actual observations, including remaining gates and exact tested candidate. No production deployment, merge, new acceptance promotion or cost.

No local action or new tests performed by GPT at this checkpoint. Original 77 complete / 23 partial / 10 open, major 4/16, SEC-03 OPEN, production NO-GO, Quant/AI HOLD, C03 offline, December 29 conditional.


**14 December 2026 — C03 owner-run read-only host preflight, 11:12–11:21 IST.** GPT reviewed screenshots: Wi-Fi connected, Windows Public profile, Domain/Private/Public firewalls enabled; no TCP listeners found on 18444/18445/8027/53; Docker Compose v5.7.0; all four C03 containers stopped; both separate C03 volumes listed; C and D have about 56 GB free each. UDP 53 is bound on all IPv4 interfaces by svchost hosting running Internet Connection Sharing (SharedAccess). Do not stop or reconfigure ICS, bind a competing DNS service or change firewall/network profile. Proposed one-name UDP/TCP 53 resolver fallback is blocked on the observed host. RFC1918 Wi-Fi address and default gateway exist (actual addresses kept local); this does not establish reverse phone-to-laptop reachability or sole hotspot client. Consider a separately approved, strictly limited private-IP HTTPS alternative with an exact IP SAN certificate, verified trust and single-peer ingress only if application origin/cookie constraints permit. Caddy supports local IP HTTPS (https://caddyserver.com/docs/automatic-https); WebAuthn relies on valid domain RP IDs (https://www.w3.org/TR/webauthn-3/), so do not claim passkey acceptance on the IP-only route or change RP validation. A stable approved hostname route is still needed for normal passkey coverage. No listener, DNS, certificate, container, account or firewall change was performed. Existing volumes retained, not certified healthy. O02 explicit scoped approval and applicable C02 gate remain; missing iPhone evidence remains blocked. 77/23/10, major 4/16, no spending, package 2 reserved.

**14 December 2026 — owner-reported C03 availability (planning only).** One Android phone is available, no iPhone is available, the owner proposes their own mobile hotspot, and Windows administrator access can be provided. Adapt the proposed lab to one specifically approved Android peer and the host only; do not substitute emulation for missing iPhone/Safari/VoiceOver evidence. The phone is also the hotspot host: reverse reachability to the laptop, local DNS capability, scoped TLS trust, and firewall/peer restrictions are unverified. Validate these prerequisites before any ingress; if they cannot be met without public exposure or weakening security, stop. Availability confirmation is not blanket permission to modify firewall, DNS, trust stores or launch services. O02 scoped approval and applicable C02 prerequisite remain pending. Only read-only local inventory may precede approval; no C03 activation, no C02 change, no provider call, no spending, no original criterion promotion. 77/23/10, major 4/16, package 2 reserved; December 29 conditional.

11 December 2026. **C03.1 complete within preparation scope. O02 approval pending. C03.2–C03.4 await approval.** Recommended environment is the existing Windows computer and Docker Desktop, a private owner-controlled Wi-Fi/LAN, and a separate locally trusted HTTPS origin for the Android and iPhone. The expected incremental cost is INR 0 with existing hardware, Wi-Fi and personal Docker Desktop use. No hosted service, cloud account, certificate service or payment is required. Actual access, certificates, mail delivery and devices still need live evidence. [Docker Desktop personal-use terms](https://docs.docker.com/subscription-billing/desktop-license/).

## Options

| Option | What it supports | Limit or decision |
| --- | --- | --- |
| **Existing owner-controlled LAN, Windows Caddy, private CA** | Android Chrome/TalkBack, iPhone Safari/VoiceOver and Windows desktop; trusted HTTPS when the public test root is installed; stable local name for new passkeys; isolated DB/mail; INR 0 | **Recommended.** Phone reachability, private DNS, certificate trust and narrowly scoped ingress require confirmation. If the current LAN cannot supply a single local record, a host-only, non-recursive CoreDNS process can answer that record for the two phones on this network. |
| **Existing isolated SSID/VLAN or spare access point** | Same local design with tighter segregation from other LAN devices; INR 0 if already available | Suitable if the host and phones can reach each other and the operator controls host addressing and DNS. Availability is unverified. No new hardware is required by the recommended plan. |
| **Private Tailscale Serve** | Valid public CA certificate with a tailnet-only route; supports phones and eligible personal plan at INR 0; app and DB stay local | Uses an external control plane and can use encrypted relay transport. The TLS hostname is publicly logged. Excluded under the current external-provider boundary. |
| **Existing loopback / browser emulation** | No network changes; suitable for desktop and simulated viewport work | Cannot provide Android/iPhone device or actual mobile screen-reader evidence. Public tunnels, public cloud staging and paid hosting are outside this scope. |

References for network alternatives and device trust. [Tailscale Serve](https://tailscale.com/docs/features/tailscale-serve), [Tailscale certificate transparency](https://tailscale.com/docs/how-to/set-up-https-certificates), [Tailscale personal pricing](https://tailscale.com/pricing), [Apple manual certificate trust](https://support.apple.com/en-ie/102390), [Android certificate management](https://support.google.com/pixelphone/answer/2844832), [RFC 8375](https://datatracker.ietf.org/doc/rfc8375/).

## Source and host findings

- Live reference at inspection was `395929964e43b3d21b3ff2e0b616d195ce691055` on `work/v3-progress-20261127`, two Markdown-only commits above the previous Codex publication. The existing IDE checkout was `623e09227f3b48de9544c2aa373f020ad75c77c6` with untracked `node_modules/`. It was left in place. Re-resolve the live branch and build the approved candidate in a fresh directory before Stage 3.
- Existing [staging guide](../../deploy/STAGING.md) and [base Compose](../../deploy/compose.yaml) target an independently provisioned HTTPS host. Its default publishes TCP 80/443 and UDP 443, requires the production profile, a nonblank provider token and external-style authenticated STARTTLS. Its Caddy direct-IP allowlist and fixed trusted-proxy subnet assume that topology. The isolated [release smoke stack](../../deploy/smoke/compose.yaml) uses localhost-only TLS and a dummy SMTP host. Neither existing stack is suitable as-is for this device test. The existing backend and web image-build instructions and fresh MySQL baselines can be reused without editing those stacks.
- Docker Engine 29.9.3, Compose v5.7.0, Caddy/MySQL/Mailpit Linux images and approximately 51 GiB of free Windows C-drive space were observed. The Wi-Fi interface uses an RFC 1918 IPv4 address and currently has Windows profile Public with the firewall enabled. The configured DNS list does not include the gateway. Router DNS administration, Wi-Fi peer reachability and the phones' capabilities are unverified. There was no native Caddy executable, no Tailscale service, and no listener on proposed ports 18444, 18445 or 8027. The shell was non-elevated.
- C02 remains on its designated loopback ports and volumes. Existing Docker containers and data volumes were preserved. Stage 1 ran no Compose stack, opened no firewall rule, added no DNS record, installed no trust root and started no reachable listener.

## Exact proposed configuration

**G05 private-state safeguard:** Keep the C03 CA storage, mail/database evidence and private environment outside the checkout whenever possible; if a project-local location is necessary, use the ignored `.c03-private/` directory and private `.env` files. Keep private-key containers out of Git and Docker build context. Do not rely on ignore rules as access control or protection of already tracked files. Check the staged path list without reading credentials before committing. Docker-context exclusions require live Docker validation in the approved isolated context; no C03 runtime has been started by this change.

| Component | Approved-stage configuration |
| --- | --- |
| Private DNS and origin | One LAN-local A record, `investsmart-c03.home.arpa` → actual Windows private Wi-Fi IPv4. Use `https://investsmart-c03.home.arpa:18445` end to end. Match `PUBLIC_URL` and `CORS_ORIGINS` exactly and keep `VITE_API_URL=/api`. Preserve device private MAC settings where supported and use stable per-network IPs or DHCP reservations. Recheck both approved addresses before opening access. |
| HTTPS and access | Run Caddy's verified native Windows binary in a temporary non-admin process. Bind only the approved LAN IPv4 on TCP 18445, use the internal issuer, and match direct peer IPs for only the two phones and the host's own IPv4. Use an isolated certificate storage directory and disable the Caddy admin endpoint, automatic redirects and HTTP/3. Add one Windows Defender Firewall rule covering the same executable, LAN address, interface, current profile, port and exact phone IPs. Preserve system firewall settings. Keep router WAN forwarding and public DNS absent. |
| Application | Compose project `investsmart-c03-device` and per-project `app`, `database` and `edge` networks. Caddy's app upstream is Windows loopback `127.0.0.1:18444`. Only the container web service belongs to `edge`. The backend has two internal networks and uses the fresh baseline and schema validation. Use independent random secrets and fresh synthetic users. Keep secure cookies, original CSRF/session checks, provider token empty, sink on backend loopback, and the 26 default-off settings. |
| Data and mail | Separate MySQL schema `investsmart_c03` and volume `investsmart-c03-device_database`, and new Mailpit volume `investsmart-c03-device_mailbox`. No MySQL, SMTP or backend port publication. SMTP capture runs only at `mailpit:1025` on the internal app bridge. Fake nonblank SMTP labels keep the app's readiness contract; auth and STARTTLS are off on this internal hop. There is no relay/forward configuration. The Mailpit UI/API is available only on Windows loopback `127.0.0.1:8027`, via a separate proxy listener. Verification and recovery links use the HTTPS origin. |
| Trust and identity | Distribute only the new public CA certificate after checking its SHA-256 fingerprint out of band. Owner installs it temporarily via Android user CA or iPhone profile and explicit full trust, as applicable. Keep its private key on the Windows account with restricted file access. The owner performs normal sign-in, TOTP, and device PIN or biometrics privately. New ordinary passkeys are scoped to `investsmart-c03.home.arpa`; Admin retains the existing TOTP policy. Mobile trust, passkeys and actual assistive technology need per-device confirmation. |

A LAN IP allowlist narrows reachability and app authentication supplies the user boundary. Use an owner-controlled network. The unencrypted backend hop uses the Windows loopback, and capture SMTP operates only inside the isolated local bridge. A manually trusted root has wider trust-store effects while installed. Remove it after the session and protect its private key throughout. Docker Desktop forwarding may collapse source addresses on the container side, so the allowlist runs on the native Windows ingress. Backend IP-based metrics can group clients behind the local proxy and are outside per-client production certification. [Caddy local HTTPS](https://caddyserver.com/docs/automatic-https#local-https), [Caddy global options](https://caddyserver.com/docs/caddyfile/options), [Docker loopback port publishing](https://docs.docker.com/engine/network/port-publishing), [Windows scoped firewall rules](https://learn.microsoft.com/powershell/module/netsecurity/new-netfirewallrule?view=windowsserver2025-ps), [Mailpit SMTP](https://mailpit.axllent.org/docs/configuration/smtp/), [Mailpit relay configuration](https://mailpit.axllent.org/docs/configuration/smtp-relay/).

### Optional local DNS when the router has no private record support

Use one native CoreDNS instance after approval. Bind TCP and UDP 53 only to the same Windows Wi-Fi IPv4. Apply two firewall rules using the same exact IP/interface/profile scoping, with the CoreDNS executable and only the two phones as remote addresses. Keep the instance authoritative for the one name with no forwarding. Peers use it only for the test Wi-Fi and restore their previous DNS settings afterward. Outside the C03 name, this fallback does not provide normal name resolution. Use the alternate path only if the applicable phone settings can be changed locally without weakening device policy. If port 53 is occupied, the LAN is not owner-controlled or either phone cannot trust the CA, stop and record the actual blocker. [CoreDNS bind](https://coredns.io/plugins/bind/), [ACL](https://coredns.io/plugins/acl/), [hosts](https://coredns.io/plugins/hosts/).

```text
investsmart-c03.home.arpa:53 {
    bind <APPROVED_HOST_IPV4>
    acl {
        allow net <ANDROID_IPV4>/32 <IPHONE_IPV4>/32
        block
    }
    hosts c03.hosts {
        ttl 60
        no_reverse
    }
}
```

The single `c03.hosts` line is `<APPROVED_HOST_IPV4> investsmart-c03.home.arpa`. The Windows operator can resolve this name through the approved LAN DNS record or a temporary single hosts entry. Actual addresses stay local.

### Offline-validated Compose proposal

For Stage 3 in a new directory, set `C03_SOURCE_DIR` to the exact fresh source checkout and supply `C03_HOST=investsmart-c03.home.arpa` with the four independent private values from an ignored, access-restricted env file. Generate each secret randomly with at least 32 bytes, using hex for the encryption field. Leave SMTP labels synthetic. Validate via `docker compose -p investsmart-c03-device --env-file <private-env> -f compose.yaml config --quiet` before startup. Check that both resulting volumes are new C03-only volumes. The preparation used fake values with no runtime. 

```yaml
name: investsmart-c03-device

services:
  mysql:
    image: mysql@sha256:a81d043930e51745522bd5c430961cf8286f0a23f0a9a2a6e0108f7ea71b0902
    environment:
      MYSQL_DATABASE: investsmart_c03
      MYSQL_USER: investsmart_c03
      MYSQL_PASSWORD: ${C03_DB_PASSWORD:?Supply a private C03 database password}
      MYSQL_ROOT_PASSWORD: ${C03_DB_ROOT_PASSWORD:?Supply a separate private root password}
    volumes:
      - database:/var/lib/mysql
      - ${C03_SOURCE_DIR:?Select the verified source directory}/deploy/mysql-init:/docker-entrypoint-initdb.d:ro
    networks: [database]
    healthcheck:
      test: [CMD, mysqladmin, ping, -h, 127.0.0.1, --silent]
      interval: 5s
      timeout: 5s
      retries: 40

  mailpit:
    image: axllent/mailpit@sha256:1c0beb8db617aa61841cfcbb166529a6c246f606059038e3b0bf08d609fbfb3d
    environment:
      MP_DATABASE: /data/mailpit.db
    volumes:
      - mailbox:/data
    networks: [app]

  backend:
    build:
      context: ${C03_SOURCE_DIR:?Select the verified source directory}
      dockerfile: deploy/Dockerfile.backend
    environment:
      SPRING_PROFILES_ACTIVE: c03-local
      DB_URL: jdbc:mysql://mysql:3306/investsmart_c03
      DB_USERNAME: investsmart_c03
      DB_PASSWORD: ${C03_DB_PASSWORD:?Supply a private C03 database password}
      JWT_SECRET: ${C03_JWT_SECRET:?Supply a private signing secret}
      SPRING_APPLICATION_JSON: >-
        {"investsmart":{"security":{"encryption-key":"${C03_ENCRYPTION_KEY:?Supply a separate private hex encryption secret}"}}}
      PUBLIC_URL: https://${C03_HOST:?Set the exact bare C03 DNS name}:18445
      CORS_ORIGINS: https://${C03_HOST:?Set the exact bare C03 DNS name}:18445
      SMTP_HOST: mailpit
      SMTP_PORT: 1025
      SMTP_USERNAME: c03-capture-only
      SMTP_PASSWORD: c03-capture-only
      MAIL_FROM: no-reply@example.invalid
      UPSTOX_API_TOKEN: ""
      AI_CHAT_URL: ""
      AI_CHAT_API_KEY: ""
      NEWS_RSS_URL: ""
    command:
      - --server.port=8080
      - --server.forward-headers-strategy=none
      - --spring.jpa.hibernate.ddl-auto=validate
      - --spring.jpa.show-sql=false
      - --spring.sql.init.mode=never
      - --investsmart.security.initialize-schema=false
      - --investsmart.security.secure-cookie=true
      - --spring.mail.properties.mail.smtp.auth=false
      - --spring.mail.properties.mail.smtp.starttls.enable=false
      - --spring.mail.properties.mail.smtp.starttls.required=false
      - --upstox.api.base-url=http://127.0.0.1:1
      - --investsmart.features.learning-enabled=false
      - --investsmart.features.agent-enabled=false
      - --investsmart.options.scheduler.enabled=false
      - --investsmart.settlement.scheduler.enabled=false
      - --investsmart.ipo.scheduler.enabled=false
      - --investsmart.paper.amo.runtime-enabled=false
      - --investsmart.paper.amo.api-enabled=false
      - --investsmart.paper.amo.scheduler-enabled=false
      - --investsmart.paper.baskets.api-enabled=false
      - --investsmart.paper.baskets.recovery-enabled=false
      - --investsmart.paper.alerts.api-enabled=false
      - --investsmart.paper.alerts.runtime-enabled=false
      - --investsmart.paper.alerts.expiry-scheduler-enabled=false
      - --investsmart.paper.depth.api-enabled=false
      - --investsmart.paper.depth.source-enabled=false
      - --investsmart.paper.funds.api-enabled=false
      - --investsmart.paper.funds.recovery-enabled=false
      - --investsmart.paper.sips.api-enabled=false
      - --investsmart.paper.sips.recovery-enabled=false
      - --investsmart.paper.listed.api-enabled=false
      - --investsmart.paper.listed.write-enabled=false
      - --investsmart.paper.listed.recovery-enabled=false
      - --investsmart.paper.derivatives.saved-api-enabled=false
      - --investsmart.paper.derivatives.closure-api-enabled=false
      - --investsmart.paper.derivatives.opening-api-enabled=false
      - --investsmart.paper.derivatives.option-opening-api-enabled=false
    depends_on:
      mysql:
        condition: service_healthy
      mailpit:
        condition: service_started
    networks: [database, app]
    read_only: true
    tmpfs: [/tmp]
    security_opt: ["no-new-privileges:true"]
    healthcheck:
      test: [CMD, curl, --fail, --silent, --max-time, "5", http://localhost:8080/health]
      interval: 10s
      timeout: 6s
      retries: 18

  web:
    build:
      context: ${C03_SOURCE_DIR:?Select the verified source directory}
      dockerfile: deploy/Dockerfile.web
    ports:
      - "127.0.0.1:18444:8080"
      - "127.0.0.1:8027:8027"
    environment:
      C03_HOST: ${C03_HOST:?Set the exact bare C03 DNS name}
    volumes:
      - ./Caddyfile:/etc/caddy/Caddyfile:ro
    depends_on:
      backend:
        condition: service_healthy
    networks: [app, edge]

volumes:
  database:
  mailbox:

networks:
  database:
    internal: true
  app:
    internal: true
  edge:
```

### Container Caddyfile

```caddyfile
{
	admin off
	auto_https off
}

http://:8080 {
	@wrongHost not host {$C03_HOST} 127.0.0.1 localhost
	respond @wrongHost "Unexpected host" 421

	header {
		Strict-Transport-Security "max-age=86400"
		X-Content-Type-Options "nosniff"
		Referrer-Policy "no-referrer"
		X-Robots-Tag "noindex, nofollow, noarchive"
	}
	request_body {
		max_size 16MB
	}
	handle_path /api/* {
		reverse_proxy backend:8080 {
			header_up Host {$C03_HOST}:18445
			header_up X-Forwarded-Proto https
		}
	}
	handle {
		root * /srv
		try_files {path} /index.html
		header Cache-Control "no-cache"
		file_server
	}
}

http://:8027 {
	@wrongHost not host 127.0.0.1 localhost
	respond @wrongHost "Operator loopback only" 421
	reverse_proxy mailpit:8025
}
```

### Native Windows Caddyfile

Supply `C03_HOST`, `C03_BIND_IPV4`, a space-separated `C03_ALLOWED_IPV4` list of the verified host and phone /32s, and `C03_CA_DATA_DIR` in protected project-local storage. Validate the exact native configuration before opening the firewall. The proposed rule uses `-Direction Inbound -Protocol TCP -LocalPort 18445 -LocalAddress <host> -RemoteAddress <android>,<iphone> -InterfaceAlias <Wi-Fi> -Profile <current> -Program <absolute-caddy-path> -Action Allow`. Use a distinct C03-only rule name for rollback.

```caddyfile
{
	admin off
	auto_https disable_redirects
	skip_install_trust
	storage file_system {
		root "{$C03_CA_DATA_DIR}"
	}
	servers {
		protocols h1 h2
	}
}

https://{$C03_HOST}:18445 {
	bind {$C03_BIND_IPV4}
	tls internal
	@denied not remote_ip {$C03_ALLOWED_IPV4}
	respond @denied "Private C03 staging" 403
	reverse_proxy 127.0.0.1:18444
}
```

## Evidence to gather after O02

| Stage | Required smoke and device evidence |
| --- | --- |
| C03.2 | Fingerprint the exact build, volumes, listeners, issuer/SAN, validity and per-device trusted TLS. Verify app/API and deep links on the single HTTPS origin, Secure/HttpOnly/SameSite session cookie, signed-out and ordinary-role denial, existing CSRF behavior, provider off and restricted routes. Confirm an allowed phone can connect and a non-allowlisted LAN peer or a phone outside the test network cannot. Confirm raw app/Mailpit/SMTP/MySQL/backend ports remain unavailable to phones. Stop ingress immediately if a denial check fails. |
| C03.3 | Open only the C03 operator inbox on loopback. Confirm the app mail-status probe, receive a synthetic verification message, verify the exact scheme/host/port and normal single-use behavior, and record selected recovery/phone-pair capture if used. Use sanitized counts and outcomes. Never retain link tokens, message bodies with secrets or factor values in published evidence. |
| C03.4 | Prepare separate Chrome/Android and Safari/iPhone rows with device and OS/browser versions. With TalkBack and VoiceOver engaged, record actual labels/headings, navigation order, focus on route entry/return, validation and status announcements. Exercise rotation, zoom, keyboard, back, offline/reconnect and the applicable [P07 protected flows](P07_MANUAL_TEST_GUIDE.md). Privately operate MFA and eligible ordinary passkeys, including one cancelled prompt and correct return. List missing devices or unavailable actions explicitly. [Android TalkBack](https://support.google.com/accessibility/android/answer/6007100), [Apple VoiceOver in Safari](https://support.apple.com/en-mide/guide/iphone/iphe4ee74be8/27/ios/27). |

For rollback or end-of-session, stop only the new Caddy process and C03 Compose services, remove the identified C03 firewall/DNS entries and remove the test root from owner-approved devices. Preserve C03 volumes, independent secrets and sanitized evidence for verification. Never issue a volume deletion or restart against the existing projects. C02 health, C02 accounts and the Monday fixture remain independent.

## Stage 1 verification record

`git ls-remote`, GitHub comparison and exact-ref file inspection confirmed provenance. `docker ps`, volume inventory and filtered Windows listener/adapter/firewall inspection established scope. `docker compose config --quiet` and structured config checks passed service, loopback host bindings, project volumes, internal networks, exact origin, private encryption mapping, 26 off flags and capture SMTP topology. Both Caddyfiles passed `caddy validate`; adapted configs confirmed separate app/mail listeners, host-only mail upstream, exact edge bind, native direct-peer matcher and internal issuer. Caddy checks used disposable `--network none --pull never` containers with no published ports and temporary stores. Native Windows proxy, local DNS service, trusted TLS, SMTP receipt, physical devices and screen readers remain untested. The only pending owner actions are in [the canonical deployment register](../../DEPLOYMENT_CHECKLIST.md#c03-o02-approval-for-a-private-device-lab).

**77 complete / 23 partial / 10 open. SEC-03 OPEN. Production NO-GO. INR 0 spent. Quant/AI HOLD.**
