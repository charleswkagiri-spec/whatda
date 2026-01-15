# Developer Migration Guide

## 🎯 Quick Reference: Old vs New Patterns

### Pattern 1: Creating a New Page

#### ❌ OLD WAY (Monolithic)
```html
<!-- predictions/me.html - 600 lines -->
<!DOCTYPE html>
<html>
<head>
    <title>My Predictions</title>
    <script src="https://unpkg.com/htmx.org@1.9.10"></script>
    <script src="https://cdn.tailwindcss.com"></script>
    <!-- ... 50 lines of repeated head content -->
</head>
<body>
    <nav>
        <!-- 80 lines of navigation duplicated everywhere -->
    </nav>
    
    <main>
        <!-- 400 lines of page content mixed with JavaScript -->
        <script>
            // 200 lines of inline JavaScript
            window.Ligitabl.predictionPage = function($el) {
                // Complex logic here
            }
        </script>
    </main>
    
    <footer>
        <!-- 30 lines of footer duplicated everywhere -->
    </footer>
</body>
</html>
```

#### ✅ NEW WAY (Component-Based)
```html
<!-- predictions/me.html - 80 lines -->
<!DOCTYPE html>
<html layout:decorate="~{layout/base}">
<head>
    <title>My Predictions</title>
    <th:block layout:fragment="scripts">
        <script src="/js/components/predictionPage.js" type="module"></script>
    </th:block>
</head>

<body>
<div layout:fragment="content">
    <div th:replace="~{components/card :: with-header('My Prediction')}">
        <div layout:fragment="card-content">
            <div th:replace="~{predictions/_prediction-card :: card}"></div>
        </div>
    </div>
</div>
</body>
</html>
```

```javascript
// static/js/components/predictionPage.js - 200 lines (organized!)
export function predictionPage() {
    return {
        // Clean, testable, organized component
    };
}
```

### Pattern 2: Rendering Lists

#### ❌ OLD WAY
```html
<div th:each="team : ${teams}">
    <div class="h-8 w-8 mr-3 bg-gray-200 rounded text-xs font-bold">
        <span th:text="${team.code}">MCI</span>
    </div>
    <div class="text-sm font-medium text-gray-900">
        <span th:text="${team.name}">Manchester City</span>
    </div>
</div>
<!-- Repeated 20 times across different pages -->
```

#### ✅ NEW WAY
```html
<!-- Use reusable component -->
<div th:each="team : ${teams}">
    <div th:replace="~{components/team-badge :: badge(${team.code}, ${team.name})}"></div>
</div>
```

### Pattern 3: HTMX Partial Updates

#### ❌ OLD WAY (Returns Full Page)
```java
@PostMapping("/swap")
public String swap(Model model) {
    // Update data
    model.addAttribute("teams", teams);
    return "predictions/me"; // Returns 600-line page!
}
```

```html
<button hx-post="/swap"
        hx-target="body"
        hx-swap="outerHTML">
    Swap
</button>
<!-- Swaps entire page - inefficient! -->
```

#### ✅ NEW WAY (Returns Fragment)
```java
@PostMapping("/swap")
public String swap(
    @RequestHeader(value = "HX-Request") String hxRequest,
    Model model) {
    
    model.addAttribute("teams", teams);
    
    if (hxRequest != null) {
        return "fragments/team-table :: table"; // Just the table!
    }
    return "predictions/me"; // Full page for non-HTMX
}
```

```html
<button hx-post="/swap"
        hx-target="#team-table"
        hx-swap="innerHTML">
    Swap
</button>
<!-- Swaps only 5KB, not 100KB! -->
```

### Pattern 4: JavaScript Organization

#### ❌ OLD WAY (Inline)
```html
<div x-data="{ teams: [[${teams}]], selected: null }">
    <!-- Inline logic mixed with HTML -->
</div>

<script>
    // 300 lines of JavaScript at bottom of file
    window.Ligitabl.predictionPage = function($el) {
        const teams = JSON.parse($el.dataset.teams || '[]');
        return {
            teams: teams,
            selectedTeam: null,
            
            teamClick(code) {
                // Complex logic here
            },
            
            submitChanges() {
                // More complex logic
            }
        };
    };
</script>
```

#### ✅ NEW WAY (External Module)
```html
<!-- Template -->
<div x-data="predictionPage"
     th:attr="data-teams=${teamsJson}">
    <!-- Clean HTML, no inline JS -->
</div>
```

```javascript
// static/js/components/predictionPage.js
/**
 * Prediction Page Component
 * Handles team selection and swapping
 */
export function predictionPage() {
    const config = {
        teams: parseJSON(this.$el.dataset.teams, [])
    };
    
    return {
        teams: config.teams,
        selectedTeam: null,
        
        teamClick(code) {
            // Organized, testable logic
        },
        
        async submitChanges() {
            // Clean, documented methods
        }
    };
}
```

```javascript
// static/js/app.js
import { predictionPage } from './components/predictionPage.js';
window.predictionPage = predictionPage;
```

## 🔄 Step-by-Step Migration

### Step 1: Update Page to Use Base Layout

**Before:**
```html
<!DOCTYPE html>
<html>
<head>
    <title>My Page</title>
    <!-- Lots of duplicated head content -->
</head>
<body>
    <nav>...</nav>
    <main>
        <!-- Your content -->
    </main>
    <footer>...</footer>
</body>
</html>
```

**After:**
```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org"
      xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
      layout:decorate="~{layout/base}">
<head>
    <title>My Page</title>
</head>

<body>
<div layout:fragment="content">
    <!-- Your content only -->
</div>
</body>
</html>
```

### Step 2: Extract Repeated Markup

**Before:**
```html
<!-- Repeated across 10 files -->
<div class="bg-white rounded-lg shadow-sm p-6">
    <div class="flex items-center justify-between mb-4">
        <h2 class="text-xl font-bold">My Card</h2>
        <button>Action</button>
    </div>
    <div>
        Content here
    </div>
</div>
```

**After:**
```html
<!-- Create components/card.html -->
<div th:fragment="with-header(title)" class="bg-white rounded-lg shadow-sm">
    <div class="px-6 py-4 border-b border-gray-200">
        <div class="flex justify-between items-center">
            <h2 class="text-xl font-bold" th:text="${title}"></h2>
            <div>
                <th:block layout:fragment="card-actions"></th:block>
            </div>
        </div>
    </div>
    <div class="px-6 py-4">
        <th:block layout:fragment="card-content"></th:block>
    </div>
</div>

<!-- Use it -->
<div th:replace="~{components/card :: with-header('My Card')}">
    <th:block layout:fragment="card-actions">
        <button>Action</button>
    </th:block>
    <div layout:fragment="card-content">
        Content here
    </div>
</div>
```

### Step 3: Move JavaScript to External Files

**Before:**
```html
<!-- At bottom of template -->
<script>
    window.myComponent = function() {
        return {
            data: [],
            init() { /* ... */ },
            loadData() { /* ... */ }
        };
    };
</script>
```

**After:**
```javascript
// static/js/components/myComponent.js
export function myComponent() {
    return {
        data: [],
        
        init() {
            this.loadData();
        },
        
        async loadData() {
            // Logic here
        }
    };
}
```

```javascript
// static/js/app.js
import { myComponent } from './components/myComponent.js';
window.myComponent = myComponent;
```

```html
<!-- In template head -->
<th:block layout:fragment="scripts">
    <script src="/js/components/myComponent.js" type="module"></script>
</th:block>
```

### Step 4: Create HTMX Fragments

**Before:**
```java
@PostMapping("/update")
public String update(Model model) {
    model.addAttribute("data", data);
    return "my-page"; // Full page
}
```

**After:**
```java
@PostMapping("/update")
public String update(
    @RequestHeader(value = "HX-Request") String hxRequest,
    Model model) {
    
    model.addAttribute("data", data);
    
    if (hxRequest != null) {
        return "fragments/data-table :: table";
    }
    return "my-page";
}
```

```html
<!-- fragments/data-table.html -->
<div th:fragment="table" id="data-table">
    <table>
        <tr th:each="item : ${data}">
            <td th:text="${item.name}"></td>
        </tr>
    </table>
</div>

<!-- Use it -->
<button hx-post="/update"
        hx-target="#data-table"
        hx-swap="outerHTML">
    Update
</button>
```

## 🎯 Common Migration Tasks

### Task: Add Loading Indicator

**Before:**
```html
<div id="loading" style="display: none;">Loading...</div>
<script>
    document.getElementById('loading').style.display = 'block';
</script>
```

**After:**
```html
<!-- Use component -->
<div th:replace="~{components/loading :: spinner-centered}"></div>

<!-- Or with HTMX -->
<button hx-post="/action">
    <span>Submit</span>
    <span class="htmx-indicator">
        <div th:replace="~{components/loading :: spinner}"></div>
    </span>
</button>
```

### Task: Show Empty State

**Before:**
```html
<div th:if="${#lists.isEmpty(items)}">
    <p>No items found</p>
</div>
```

**After:**
```html
<div th:if="${#lists.isEmpty(items)}">
    <div th:replace="~{components/empty-state :: with-icon(
        '📭',
        'No items yet',
        'Get started by adding your first item'
    )}"></div>
</div>
```

### Task: Add Pagination

**Before:**
```html
<div class="flex justify-between">
    <a th:if="${page > 1}"
       th:href="@{/items(page=${page - 1})}">
        Previous
    </a>
    <span>Page [[${page}]] of [[${totalPages}]]</span>
    <a th:if="${page < totalPages}"
       th:href="@{/items(page=${page + 1})}">
        Next
    </a>
</div>
```

**After:**
```html
<nav th:replace="~{components/pagination :: pagination(
    ${page},
    ${totalPages},
    '/items'
)}"></nav>
```

## 🐛 Troubleshooting

### Issue: Alpine Not Working After HTMX Swap

**Problem:**
```html
<div hx-get="/data"
     hx-target="#content">
    Load
</div>

<div id="content" x-data="myComponent">
    <!-- After HTMX swap, Alpine doesn't work! -->
</div>
```

**Solution:**
Alpine needs to be reinitialized after HTMX swaps. This is already done in `app.js`:

```javascript
// In app.js (already implemented)
document.body.addEventListener('htmx:afterSwap', (event) => {
    if (window.Alpine && event.detail.target.querySelector('[x-data]')) {
        window.Alpine.initTree(event.detail.target);
    }
});
```

### Issue: Fragment Not Found

**Problem:**
```
org.thymeleaf.exceptions.TemplateInputException: 
Error resolving template "components/card :: header"
```

**Solution:**
1. Check fragment name: `th:fragment="header"` (not "Header")
2. Check file path: `components/card.html` (not "Cards.html")
3. Check fragment exists in file
4. Use correct syntax: `~{components/card :: header}`

### Issue: HTMX Returns Full Page Instead of Fragment

**Problem:**
HTMX request returns entire page, causing duplication.

**Solution:**
Check controller returns fragment for HTMX requests:

```java
@GetMapping("/data")
public String getData(
    @RequestHeader(value = "HX-Request", required = false) String hxRequest,
    Model model) {
    
    model.addAttribute("data", data);
    
    // Return fragment for HTMX
    if (hxRequest != null && !hxRequest.isBlank()) {
        return "fragments/data-table :: table";
    }
    
    // Full page for normal requests
    return "data-page";
}
```

### Issue: Thymeleaf Syntax in Alpine

**Problem:**
```html
<div x-data="{ teams: [[${teams}]] }">
<!-- JavaScript error: Unexpected token -->
```

**Solution:**
Pass data via attributes, not inline:

```html
<!-- Template -->
<div x-data="myComponent"
     th:attr="data-teams=${teamsJson}">
```

```javascript
// Component
export function myComponent() {
    const teams = JSON.parse(this.$el.dataset.teams || '[]');
    return { teams };
}
```

## 📝 Checklist for New Pages

When creating a new page:

- [ ] Extends `layout/base.html`
- [ ] Uses page title: `<title>My Page</title>`
- [ ] Content in `layout:fragment="content"`
- [ ] Reuses existing components where possible
- [ ] External JavaScript in `/js/components/`
- [ ] Registered in `app.js`
- [ ] HTMX fragments for dynamic sections
- [ ] Controller returns fragments for HTMX requests
- [ ] Mobile-responsive (test at 375px)
- [ ] Keyboard navigation works
- [ ] No inline JavaScript
- [ ] No duplicated markup

## 🎓 Learning Path

### Week 1: Understand the Structure
1. Read `REFACTORING_COMPLETE.md`
2. Explore `layout/base.html`
3. Review component library in `components/`
4. Study one refactored page (`predictions/me.html`)

### Week 2: Practice with Components
1. Create a new page using base layout
2. Use 5+ existing components
3. Create one new reusable component
4. Add it to component library

### Week 3: Master HTMX + Alpine
1. Add HTMX partial update to a page
2. Create fragment for HTMX response
3. Build an Alpine component
4. Register and use it

### Week 4: Advanced Patterns
1. Compose complex UIs from fragments
2. Create private fragments for page sections
3. Optimize HTMX responses
4. Add loading states and error handling

## 📚 Reference

### Key Files to Know

| File | Purpose |
|------|---------|
| `layout/base.html` | Master layout for all pages |
| `components/*.html` | Reusable UI components |
| `fragments/*.html` | HTMX response fragments |
| `static/js/app.js` | Application initialization |
| `static/js/components/*.js` | Alpine components |

### Quick Syntax Reference

**Include component:**
```html
<div th:replace="~{components/card :: simple}"></div>
```

**Pass parameters:**
```html
<div th:replace="~{components/card :: with-header('Title')}"></div>
```

**Fragment with content:**
```html
<div th:replace="~{components/card :: simple}">
    <div layout:fragment="card-content">
        Content here
    </div>
</div>
```

**HTMX swap:**
```html
<button hx-get="/data"
        hx-target="#content"
        hx-swap="innerHTML">
    Load
</button>
```

**Alpine component:**
```html
<div x-data="myComponent"
     th:attr="data-config=${configJson}">
</div>
```

## 💡 Pro Tips

1. **Start small** - Migrate one page at a time
2. **Reuse first** - Check component library before creating new
3. **Name clearly** - Component names should be descriptive
4. **Document parameters** - Help future developers
5. **Test both paths** - Full page AND HTMX requests
6. **Mobile first** - Design for mobile, enhance for desktop
7. **Keep it simple** - Don't over-engineer
8. **Ask for help** - Code review before merging

---

**Questions?** Check `REFACTORING_COMPLETE.md` or ask the team!

