$(function () {
  function showError(message) {
    $('#feedback').removeClass('d-none').text(message);
  }

  function refreshToken(done) {
    const refreshToken = localStorage.getItem('refreshToken');
    if (!refreshToken) {
      window.location.href = '/login';
      return;
    }
    $.ajax({
      type: 'POST',
      url: '/auth/refresh',
      contentType: 'application/json; charset=utf-8',
      data: JSON.stringify({ refreshToken: refreshToken }),
      success: function (data) {
        localStorage.setItem('token', data.token);
        localStorage.setItem('refreshToken', data.refreshToken);
        done();
      },
      error: function () {
        localStorage.removeItem('token');
        localStorage.removeItem('refreshToken');
        window.location.href = '/login';
      }
    });
  }

  function loadProfile(retried) {
    $.ajax({
      type: 'GET',
      url: '/users/me',
      dataType: 'json',
      beforeSend: function (xhr) {
        xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.getItem('token'));
      },
      success: function (user) {
        $('#fullName').text(user.fullName);
        $('#email').text(user.email);
        if (user.images) $('#images').attr('src', user.images);
      },
      error: function (xhr) {
        if (xhr.status === 401 && !retried) {
          refreshToken(function () { loadProfile(true); });
        } else {
          showError('Không lấy được hồ sơ. Hãy đăng nhập lại.');
        }
      }
    });
  }

  $('#loginForm').on('submit', function (event) {
    event.preventDefault();
    $.ajax({
      type: 'POST',
      url: '/auth/login',
      data: JSON.stringify({ email: $('#email').val(), password: $('#password').val() }),
      contentType: 'application/json; charset=utf-8',
      success: function (data) {
        localStorage.setItem('token', data.token);
        localStorage.setItem('refreshToken', data.refreshToken);
        window.location.href = '/user/profile';
      },
      error: function (xhr) {
        showError(xhr.responseJSON?.message || 'Login failed');
      }
    });
  });

  if (window.location.pathname === '/user/profile') {
    if (!localStorage.getItem('token')) window.location.href = '/login';
    else loadProfile(false);
  }

  $('#logout').on('click', function () {
    function sendLogout(retried) {
      $.ajax({
        type: 'POST',
        url: '/auth/logout',
        beforeSend: function (xhr) {
          xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.getItem('token'));
        },
        complete: function (xhr) {
          if (xhr.status === 401 && !retried) refreshToken(function () { sendLogout(true); });
          else {
            localStorage.removeItem('token');
            localStorage.removeItem('refreshToken');
            window.location.href = '/login';
          }
        }
      });
    }
    sendLogout(false);
  });
});
