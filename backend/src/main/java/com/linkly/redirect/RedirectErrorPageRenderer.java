package com.linkly.redirect;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

@Component
public class RedirectErrorPageRenderer {

    public String renderErrorPage(int statusCode, String title, String message, String frontendUrl) {
        String safeTitle = HtmlUtils.htmlEscape(title);
        String safeMessage = HtmlUtils.htmlEscape(message);
        String safeFrontend = HtmlUtils.htmlEscape(frontendUrl != null ? frontendUrl : "/");

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>%d — %s | Linkly</title>
                  <style>
                    :root { color-scheme: light dark; }
                    body {
                      margin: 0;
                      min-height: 100vh;
                      display: flex;
                      align-items: center;
                      justify-content: center;
                      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                      background: #09090b;
                      color: #fafafa;
                      padding: 24px;
                    }
                    .card {
                      max-width: 460px;
                      width: 100%%;
                      background: #18181b;
                      border: 1px solid #27272a;
                      border-radius: 16px;
                      padding: 36px;
                      text-align: center;
                      box-shadow: 0 20px 45px rgba(0, 0, 0, 0.4);
                    }
                    .badge {
                      display: inline-block;
                      padding: 4px 12px;
                      border-radius: 9999px;
                      background: rgba(99, 102, 241, 0.15);
                      color: #818cf8;
                      font-size: 13px;
                      font-weight: 600;
                      margin-bottom: 16px;
                    }
                    h1 { margin: 0 0 10px; font-size: 24px; font-weight: 700; }
                    p { margin: 0 0 24px; color: #a1a1aa; font-size: 15px; line-height: 1.6; }
                    a.btn {
                      display: inline-block;
                      padding: 10px 20px;
                      border-radius: 10px;
                      background: #6366f1;
                      color: #ffffff;
                      text-decoration: none;
                      font-weight: 600;
                      font-size: 14px;
                    }
                    a.btn:hover { background: #4f46e5; }
                  </style>
                </head>
                <body>
                  <div class="card">
                    <div class="badge">HTTP %d</div>
                    <h1>%s</h1>
                    <p>%s</p>
                    <a class="btn" href="%s">Go to Linkly</a>
                  </div>
                </body>
                </html>
                """.formatted(statusCode, safeTitle, statusCode, safeTitle, safeMessage, safeFrontend);
    }
}
