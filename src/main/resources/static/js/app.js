// Small, dependency-free enhancements. Every page still works without JavaScript.
(function () {
    'use strict';

    function onReady(callback) {
        if (document.readyState === 'loading') {
            document.addEventListener('DOMContentLoaded', callback);
        } else {
            callback();
        }
    }

    // Forms with data-confirm ask for confirmation in a modal before submitting.
    function setUpConfirmations() {
        var modalElement = document.getElementById('confirmModal');
        if (!modalElement || !window.bootstrap) {
            return;
        }
        var modal = bootstrap.Modal.getOrCreateInstance(modalElement);
        var title = modalElement.querySelector('[data-confirm-title]');
        var message = modalElement.querySelector('[data-confirm-message]');
        var accept = modalElement.querySelector('[data-confirm-accept]');
        var pendingForm = null;

        document.addEventListener('submit', function (event) {
            var form = event.target;
            if (!(form instanceof HTMLFormElement) || !form.dataset.confirm) {
                return;
            }
            event.preventDefault();
            pendingForm = form;
            title.textContent = form.dataset.confirmTitle || 'Are you sure?';
            message.textContent = form.dataset.confirm;
            accept.textContent = form.dataset.confirmAction || 'Confirm';
            modal.show();
        });

        accept.addEventListener('click', function () {
            if (pendingForm) {
                accept.disabled = true;
                pendingForm.submit();
            }
        });

        modalElement.addEventListener('hidden.bs.modal', function () {
            pendingForm = null;
            accept.disabled = false;
        });
    }

    // Success messages close by themselves; errors stay until dismissed.
    function setUpFlashMessages() {
        document.querySelectorAll('[data-autodismiss]').forEach(function (alert) {
            setTimeout(function () {
                if (window.bootstrap) {
                    bootstrap.Alert.getOrCreateInstance(alert).close();
                }
            }, 5000);
        });
    }

    // Show / hide password buttons.
    function setUpPasswordToggles() {
        document.querySelectorAll('[data-toggle-password]').forEach(function (button) {
            button.addEventListener('click', function () {
                var input = document.getElementById(button.dataset.togglePassword);
                var show = input.type === 'password';
                input.type = show ? 'text' : 'password';
                button.querySelector('i').className = show ? 'bi bi-eye-slash' : 'bi bi-eye';
                button.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
            });
        });
    }

    // Filters apply as soon as a select changes.
    function setUpAutoSubmit() {
        document.querySelectorAll('[data-autosubmit]').forEach(function (field) {
            field.addEventListener('change', function () {
                field.form.requestSubmit();
            });
        });
    }

    // Avoid double submissions on slow connections.
    function setUpSubmitGuards() {
        document.querySelectorAll('form[data-submit-guard]').forEach(function (form) {
            form.addEventListener('submit', function () {
                form.querySelectorAll('button[type="submit"]').forEach(function (button) {
                    button.disabled = true;
                });
            });
        });
    }

    onReady(function () {
        setUpConfirmations();
        setUpFlashMessages();
        setUpPasswordToggles();
        setUpAutoSubmit();
        setUpSubmitGuards();
    });
})();
