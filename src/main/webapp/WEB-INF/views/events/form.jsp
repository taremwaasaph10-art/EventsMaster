<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="creating" value="${event.id == 0}"/>
<c:set var="pageTitle" value="${creating ? 'Add' : 'Edit'} event"/>
<c:set var="nav" value="events"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>${creating ? 'Add' : 'Edit'} event</h1>
        <p><a href="${ctx}/events">← Back to events</a></p>
    </div>
</div>

<c:if test="${empty categories or empty venues}">
    <div class="alert alert-error" role="alert">
        An event needs a category and a venue.
        <c:if test="${empty categories}">There are no <a href="${ctx}/categories">categories</a> yet. </c:if>
        <c:if test="${empty venues}">There are no <a href="${ctx}/venues">venues</a> yet.</c:if>
    </div>
</c:if>

<div class="card">
    <form class="form form-wide" method="post" action="${ctx}/events/save" enctype="multipart/form-data" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <c:if test="${not creating}"><input type="hidden" name="id" value="${event.id}"></c:if>

        <div class="field">
            <label for="title">Title</label>
            <input type="text" id="title" name="title" maxlength="150" required
                   class="${not empty errors.title ? 'invalid' : ''}" value="<c:out value='${event.title}'/>">
            <c:if test="${not empty errors.title}"><div class="error">${errors.title}</div></c:if>
        </div>

        <div class="field">
            <label for="description">Description <span class="sub">(optional)</span></label>
            <textarea id="description" name="description" rows="4" maxlength="5000"
                      class="${not empty errors.description ? 'invalid' : ''}"><c:out value="${event.description}"/></textarea>
            <c:if test="${not empty errors.description}"><div class="error">${errors.description}</div></c:if>
        </div>

        <div class="field-row">
            <div class="field">
                <label for="categoryId">Category</label>
                <select id="categoryId" name="categoryId" class="${not empty errors.categoryId ? 'invalid' : ''}">
                    <option value="">Choose…</option>
                    <c:forEach var="cat" items="${categories}">
                        <option value="${cat.id}" ${event.categoryId == cat.id ? 'selected' : ''}><c:out value="${cat.name}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty errors.categoryId}"><div class="error">${errors.categoryId}</div></c:if>
            </div>
            <div class="field">
                <label for="venueId">Venue</label>
                <select id="venueId" name="venueId" class="${not empty errors.venueId ? 'invalid' : ''}">
                    <option value="">Choose…</option>
                    <c:forEach var="v" items="${venues}">
                        <option value="${v.id}" ${event.venueId == v.id ? 'selected' : ''}><c:out value="${v.name}"/> (${v.capacity} places)</option>
                    </c:forEach>
                </select>
                <c:if test="${not empty errors.venueId}"><div class="error"><c:out value="${errors.venueId}"/></div></c:if>
            </div>
        </div>

        <div class="field-row">
            <div class="field">
                <label for="startAt">Starts</label>
                <input type="datetime-local" id="startAt" name="startAt" required
                       class="${not empty errors.startAt ? 'invalid' : ''}" value="${event.startInput}">
                <c:if test="${not empty errors.startAt}"><div class="error">${errors.startAt}</div></c:if>
            </div>
            <div class="field">
                <label for="endAt">Ends</label>
                <input type="datetime-local" id="endAt" name="endAt" required
                       class="${not empty errors.endAt ? 'invalid' : ''}" value="${event.endInput}">
                <c:if test="${not empty errors.endAt}"><div class="error">${errors.endAt}</div></c:if>
            </div>
        </div>

        <div class="field-row">
            <div class="field">
                <label for="maxParticipants">Maximum participants</label>
                <input type="number" id="maxParticipants" name="maxParticipants" min="1" step="1" required
                       class="${not empty errors.maxParticipants ? 'invalid' : ''}"
                       value="${event.maxParticipants > 0 ? event.maxParticipants : ''}">
                <c:choose>
                    <c:when test="${not empty errors.maxParticipants}"><div class="error"><c:out value="${errors.maxParticipants}"/></div></c:when>
                    <c:when test="${not creating}"><div class="hint">${event.reservedSeats} seat${event.reservedSeats == 1 ? '' : 's'} reserved so far.</div></c:when>
                    <c:otherwise><div class="hint">Cannot exceed the venue's capacity.</div></c:otherwise>
                </c:choose>
            </div>
            <div class="field">
                <label for="price">Price per seat (DZD)</label>
                <input type="number" id="price" name="price" min="0" step="0.01" required
                       class="${not empty errors.price ? 'invalid' : ''}" value="${event.price}">
                <c:choose>
                    <c:when test="${not empty errors.price}"><div class="error">${errors.price}</div></c:when>
                    <c:otherwise><div class="hint">Enter 0 for a free event.</div></c:otherwise>
                </c:choose>
            </div>
        </div>

        <div class="field-row">
            <div class="field">
                <label for="status">Status</label>
                <select id="status" name="status">
                    <c:forEach var="s" items="${statuses}">
                        <option value="${s}" ${event.status == s ? 'selected' : ''}>${s.label}</option>
                    </c:forEach>
                </select>
                <c:choose>
                    <c:when test="${not empty errors.status}"><div class="error">${errors.status}</div></c:when>
                    <c:otherwise><div class="hint">Only published events are shown to participants.</div></c:otherwise>
                </c:choose>
            </div>
            <c:if test="${currentUser.admin}">
                <div class="field">
                    <label for="organizerId">Organizer</label>
                    <select id="organizerId" name="organizerId" class="${not empty errors.organizerId ? 'invalid' : ''}">
                        <option value="">Choose…</option>
                        <c:forEach var="o" items="${organizers}">
                            <option value="${o.id}" ${event.organizerId == o.id ? 'selected' : ''}><c:out value="${o.fullName}"/></option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errors.organizerId}"><div class="error">${errors.organizerId}</div></c:if>
                </div>
            </c:if>
        </div>

        <div class="field">
            <label for="image">Illustration image <span class="sub">(optional)</span></label>
            <c:if test="${not empty event.imagePath}">
                <div class="image-current">
                    <img src="${ctx}/uploads/${event.imagePath}" alt="Current illustration">
                    <label class="check"><input type="checkbox" name="removeImage" value="1"> Remove this image</label>
                </div>
            </c:if>
            <input type="file" id="image" name="image" accept="image/jpeg,image/png,image/webp"
                   class="${not empty errors.image ? 'invalid' : ''}">
            <c:choose>
                <c:when test="${not empty errors.image}"><div class="error">${errors.image}</div></c:when>
                <c:otherwise><div class="hint">JPEG, PNG or WebP, up to 2 MB.<c:if test="${not empty event.imagePath}"> Choosing a file replaces the current image.</c:if></div></c:otherwise>
            </c:choose>
        </div>

        <c:if test="${not empty errors}">
            <p class="sub">If you had chosen an image, choose it again before saving.</p>
        </c:if>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">${creating ? 'Add event' : 'Save changes'}</button>
            <a class="btn" href="${ctx}/events">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
