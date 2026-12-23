import Link from "next/link";
import Image from "next/image";
import { siteConfig } from "@/config/site";
import { Logo } from "@/components/logo";
import { GitHubIcon } from "@/components/icons";
import matrixImg from "@/assets/matrix.png";
import logoImg from "@/assets/ntn.png";

export function Footer() {
  const currentYear = new Date().getFullYear();

  return (
    <footer className="border-t border-border bg-background" aria-label="Footer">
      <div className="mx-auto max-w-screen-2xl px-4 py-12 lg:px-8">
        <div className="grid grid-cols-2 gap-8 md:grid-cols-4 lg:grid-cols-4">
          {/* Brand */}
          <div className="col-span-2 md:col-span-4 lg:col-span-1">
            <Logo className="mb-4" />
            <p className="max-w-xs text-sm text-muted-foreground">
              The modern Java ME emulator. Fast, isolated, lightweight, and open
              source.
            </p>
            <div className="mt-4 flex items-center gap-3">
              <a
                href={siteConfig.github}
                target="_blank"
                rel="noopener noreferrer"
                className="flex h-8 w-8 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:text-foreground"
                aria-label="GitHub"
              >
                <GitHubIcon className="h-4 w-4" />
              </a>
            </div>
          </div>

          {/* Product */}
          <div>
            <h3 className="mb-3 text-sm font-semibold text-foreground">
              Product
            </h3>
            <ul className="space-y-2">
              {siteConfig.footer.product.map((item) => (
                <li key={item.title}>
                  <Link
                    href={item.href}
                    className="text-sm text-muted-foreground transition-colors hover:text-foreground"
                  >
                    {item.title}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Resources */}
          <div>
            <h3 className="mb-3 text-sm font-semibold text-foreground">
              Resources
            </h3>
            <ul className="space-y-2">
              {siteConfig.footer.resources.map((item) => (
                <li key={item.title}>
                  <Link
                    href={item.href}
                    className="text-sm text-muted-foreground transition-colors hover:text-foreground"
                  >
                    {item.title}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Community */}
          <div>
            <h3 className="mb-3 text-sm font-semibold text-foreground">
              Community
            </h3>
            <ul className="space-y-2">
              {siteConfig.footer.community.map((item) => (
                <li key={item.title}>
                  {item.href.startsWith("http") ? (
                    <a
                      href={item.href}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="text-sm text-muted-foreground transition-colors hover:text-foreground"
                    >
                      {item.title}
                    </a>
                  ) : (
                    <Link
                      href={item.href}
                      className="text-sm text-muted-foreground transition-colors hover:text-foreground"
                    >
                      {item.title}
                    </Link>
                  )}
                </li>
              ))}
            </ul>
          </div>
        </div>

        <div className="mt-12 border-t border-border pt-8 flex flex-col items-center justify-center gap-4 text-center">
          {/* Pill: Neutron Logo | GitHub Repo */}
          <div className="inline-flex items-center gap-3 rounded-full border border-border bg-muted/40 px-4 py-1.5 shadow-sm">
            <Link
              href="/"
              className="flex items-center gap-1.5 transition-opacity hover:opacity-85"
              aria-label="Neutron Home"
            >
              <Image
                src={logoImg}
                alt="Neutron Logo"
                width={20}
                height={20}
                className="h-5 w-5 object-contain shrink-0"
              />
            </Link>

            <span aria-hidden="true" className="h-4 w-px bg-border shrink-0" />

            <a
              href={siteConfig.github}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center gap-2 text-xs font-medium text-foreground/90 transition-colors hover:text-foreground"
            >
              <GitHubIcon className="h-4 w-4 shrink-0" />
              <span>nsomatrix/neutron</span>
            </a>
          </div>

          {/* NSOMatrix Lockup */}
          <a
            href="https://github.com/nsomatrix"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center gap-3 transition-opacity hover:opacity-90"
          >
            <Image
              src={matrixImg}
              alt="NSOMatrix Logo"
              width={36}
              height={36}
              className="h-8 w-auto object-contain shrink-0"
            />
            <span aria-hidden="true" className="h-4 w-px bg-border shrink-0" />
            <span className="text-xs text-muted-foreground">
              Powered by <span className="font-semibold text-foreground">NSOMatrix™</span>
            </span>
          </a>

          <p className="text-xs text-muted-foreground">
            © {currentYear} {siteConfig.name}.
          </p>
        </div>
      </div>
    </footer>
  );
}
