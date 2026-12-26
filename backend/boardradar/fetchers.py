"""RSS/Atom, Sitemap XML, and permitted public HTML feed adapters."""
from __future__ import annotations

import html
import re
import xml.etree.ElementTree as ET
from dataclasses import dataclass


@dataclass
class RawItem:
    title: str
    url: str
    summary: str
    published: str | None = None
    source_name: str = ""
    source_type: str = "RSS"


def strip_html(raw: str) -> str:
    text = re.sub(r"<script.*?</script>", " ", raw, flags=re.I | re.S)
    text = re.sub(r"<style.*?</style>", " ", text, flags=re.I | re.S)
    text = re.sub(r"<[^>]+>", " ", text)
    text = html.unescape(text)
    return re.sub(r"\s+", " ", text).strip()


def parse_rss_or_atom(xml_text: str, source_name: str) -> list[RawItem]:
    items: list[RawItem] = []
    try:
        root = ET.fromstring(xml_text)
    except ET.ParseError:
        return items

    # RSS 2.0
    for node in root.findall(".//item"):
        title = (node.findtext("title") or "").strip()
        link = (node.findtext("link") or "").strip()
        desc = strip_html(node.findtext("description") or "")
        pub = (node.findtext("pubDate") or "").strip() or None
        if title and link:
            items.append(RawItem(title=title, url=link, summary=desc[:600], published=pub, source_name=source_name, source_type="RSS"))

    # Atom
    ns = {"atom": "http://www.w3.org/2005/Atom"}
    for entry in root.findall(".//atom:entry", ns):
        title = (entry.findtext("atom:title", default="", namespaces=ns) or "").strip()
        link_el = entry.find("atom:link", ns)
        link = link_el.attrib.get("href", "").strip() if link_el is not None else ""
        summary = strip_html(
            entry.findtext("atom:summary", default="", namespaces=ns)
            or entry.findtext("atom:content", default="", namespaces=ns)
            or ""
        )
        pub = (entry.findtext("atom:updated", default="", namespaces=ns) or entry.findtext("atom:published", default="", namespaces=ns) or "").strip() or None
        if title and link:
            items.append(RawItem(title=title, url=link, summary=summary[:600], published=pub, source_name=source_name, source_type="ATOM"))

    return items


def parse_sitemap_urls(xml_text: str, keyword_filter: list[str] | None = None) -> list[str]:
    urls: list[str] = []
    try:
        root = ET.fromstring(xml_text)
    except ET.ParseError:
        return urls
    keywords = [k.lower() for k in (keyword_filter or ["contest", "challenge", "competition", "design", "hackathon"])]
    for loc in root.iter():
        if loc.tag.endswith("loc") and loc.text:
            u = loc.text.strip()
            if any(k in u.lower() for k in keywords):
                urls.append(u)
    return urls[:50]


def extract_html_metadata(html_text: str, page_url: str, source_name: str) -> RawItem:
    title_match = re.search(r"<title[^>]*>(.*?)</title>", html_text, flags=re.I | re.S)
    title = strip_html(title_match.group(1)) if title_match else page_url
    meta_desc = re.search(r'<meta[^>]+name=["\']description["\'][^>]+content=["\']([^"\']+)["\']', html_text, flags=re.I)
    summary = strip_html(meta_desc.group(1)) if meta_desc else strip_html(html_text)[:600]
    return RawItem(title=title[:180], url=page_url, summary=summary, source_name=source_name, source_type="HTML")
